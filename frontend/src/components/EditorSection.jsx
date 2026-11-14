import { useState, useRef } from 'react';
import Editor from '@monaco-editor/react';
import { Play, GitMerge, FileCode, CheckCircle, AlertTriangle, ShieldAlert, Download, Upload, AlertCircle } from 'lucide-react';
import { api } from '../api/client';

const DEFAULT_MIGRATION_SQL = `-- ShadowBase: Two-Table Merge Migration
-- Scenario: Merge 'user_profiles' into 'users' table
-- Notice: This drops 'user_profiles', causing breaking changes for unmigrated services!

ALTER TABLE users ADD COLUMN IF NOT EXISTS first_name VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS last_name VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS phone VARCHAR(50);
ALTER TABLE users ADD COLUMN IF NOT EXISTS address TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS bio TEXT;

UPDATE users u
SET first_name = p.first_name,
    last_name = p.last_name,
    phone = p.phone,
    address = p.address,
    bio = p.bio
FROM user_profiles p
WHERE u.id = p.user_id;

DROP TABLE user_profiles;
`;

const SAMPLE_QUERY_SQL = `SELECT id, username, email, first_name, last_name, phone FROM users LIMIT 5;`;

export default function EditorSection({
  activeEnvironment,
  onExecuteQuery,
  onApplyMigration,
}) {
  const [sql, setSql] = useState(DEFAULT_MIGRATION_SQL);
  const [running, setRunning] = useState(false);
  const [analyzing, setAnalyzing] = useState(false);
  const [result, setResult] = useState(null);
  const [astReport, setAstReport] = useState(null);
  const [activeTab, setActiveTab] = useState('merge');
  const fileInputRef = useRef(null);

  const handleRun = async () => {
    if (!activeEnvironment) {
      alert('Please select or create an active shadow environment first.');
      return;
    }
    setRunning(true);
    try {
      const res = await onExecuteQuery(activeEnvironment.id, sql);
      setResult(res);
    } catch (err) {
      setResult({ success: false, errorMessage: err.message, executionTimeMs: 0 });
    } finally {
      setRunning(false);
    }
  };

  const handleMigrate = async () => {
    if (!activeEnvironment) {
      alert('Please select or create an active shadow environment first.');
      return;
    }
    if (!confirm('Apply this migration to the shadow database? This will execute the SQL and alter the isolated schema.')) {
      return;
    }
    setRunning(true);
    try {
      const res = await onApplyMigration(activeEnvironment.id, sql);
      setResult(res);
    } catch (err) {
      setResult({ success: false, errorMessage: err.message, executionTimeMs: 0 });
    } finally {
      setRunning(false);
    }
  };

  const handleAnalyze = async () => {
    setAnalyzing(true);
    try {
      const rep = await api.analyzeMigration(activeEnvironment?.id, sql);
      setAstReport(rep);
    } catch (err) {
      alert(`AST Analysis error: ${err.message}`);
    } finally {
      setAnalyzing(false);
    }
  };

  const handleExportSql = () => {
    const blob = new Blob([sql], { type: 'text/sql' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `shadowbase_migration_${Date.now()}.sql`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleFileChange = (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = (evt) => {
      setSql(evt.target?.result || '');
    };
    reader.readAsText(file);
  };

  const selectPreset = (type) => {
    setActiveTab(type);
    if (type === 'merge') {
      setSql(DEFAULT_MIGRATION_SQL);
    } else if (type === 'query') {
      setSql(SAMPLE_QUERY_SQL);
    } else if (type === 'legacy') {
      setSql(`-- Legacy Application Query (will fail if user_profiles is dropped!)
INSERT INTO user_profiles (user_id, first_name, last_name, phone, address, bio)
VALUES (1, 'Jane', 'Doe', '+1-555-9000', 'West St', 'Legacy client write');
`);
    }
  };

  return (
    <div className="glass-card editor-section-wrapper">
      <div className="card-top-glow glow-cyan-bar"></div>
      
      {/* Editor Header */}
      <div className="card-header-styled">
        <div className="header-title-flex">
          <div className="icon-badge badge-cyan">
            <FileCode size={18} />
          </div>
          <div>
            <h3>Monaco SQL Workbench & AST Inspector</h3>
            <p>Author, analyze AST blast-radius, and test migrations safely</p>
          </div>
        </div>

        <div className="workbench-tools">
          <div className="preset-pill-group">
            <button
              className={`preset-pill ${activeTab === 'merge' ? 'preset-active' : ''}`}
              onClick={() => selectPreset('merge')}
            >
              Merge Tables
            </button>
            <button
              className={`preset-pill ${activeTab === 'legacy' ? 'preset-active' : ''}`}
              onClick={() => selectPreset('legacy')}
            >
              Legacy Write
            </button>
            <button
              className={`preset-pill ${activeTab === 'query' ? 'preset-active' : ''}`}
              onClick={() => selectPreset('query')}
            >
              Select Users
            </button>
          </div>

          <div className="file-actions-group">
            <button className="btn-icon-label" onClick={handleExportSql} title="Export SQL to file">
              <Download size={13} />
              <span>Export</span>
            </button>
            <button className="btn-icon-label" onClick={() => fileInputRef.current?.click()} title="Load SQL file">
              <Upload size={13} />
              <span>Load</span>
            </button>
            <input
              type="file"
              ref={fileInputRef}
              style={{ display: 'none' }}
              accept=".sql"
              onChange={handleFileChange}
            />
          </div>
        </div>
      </div>

      <div className="card-content editor-panel-body">
        {/* Monaco Window Frame */}
        <div className="monaco-window-frame">
          <div className="window-titlebar">
            <div className="window-dots">
              <span className="dot dot-red"></span>
              <span className="dot dot-yellow"></span>
              <span className="dot dot-green"></span>
            </div>
            <div className="window-filename mono">
              <span>migration_script.sql</span>
              <span className="window-lang">PostgreSQL 17</span>
            </div>
            <div className="target-badge-pill mono">
              {activeEnvironment ? `${activeEnvironment.host}:${activeEnvironment.port}` : 'No container'}
            </div>
          </div>

          <div className="monaco-wrapper">
            <Editor
              height="280px"
              defaultLanguage="sql"
              theme="vs-dark"
              value={sql}
              onChange={(val) => setSql(val || '')}
              options={{
                minimap: { enabled: false },
                fontSize: 13,
                fontFamily: "'JetBrains Mono', monospace",
                lineNumbers: 'on',
                scrollBeyondLastLine: false,
                automaticLayout: true,
                wordWrap: 'on',
                tabSize: 2,
                cursorBlinking: 'smooth',
                renderLineHighlight: 'all',
              }}
            />
          </div>
        </div>

        {/* Action Controls Bar */}
        <div className="workbench-controls-bar">
          <div className="left-controls">
            <button
              className="btn btn-glass-cyan"
              onClick={handleAnalyze}
              disabled={analyzing}
              title="Parse SQL Abstract Syntax Tree (AST) to predict breaking changes"
            >
              <ShieldAlert size={15} className="text-cyan" />
              <span>{analyzing ? 'Analyzing AST...' : 'Pre-flight AST Risk Analysis'}</span>
            </button>
          </div>

          <div className="right-controls">
            <button
              className="btn btn-glass"
              onClick={handleRun}
              disabled={running || !activeEnvironment}
              title="Execute SQL query against active container"
            >
              <Play size={14} className="text-emerald" />
              <span>Execute Query</span>
            </button>
            <button
              className="btn btn-amber glow-amber"
              onClick={handleMigrate}
              disabled={running || !activeEnvironment}
              title="Apply Table Merge Migration to shadow DB"
            >
              <GitMerge size={15} />
              <span>Apply Migration to Shadow DB</span>
            </button>
          </div>
        </div>

        {/* AST Analysis Drawer */}
        {astReport && (
          <div className={`ast-report-card ast-risk-${astReport.riskLevel.toLowerCase()}`}>
            <div className="ast-card-header">
              <div className="ast-risk-badge-group">
                <ShieldAlert size={18} />
                <span className="ast-title-text">AST Pre-Flight Risk Assessment:</span>
                <span className={`risk-badge-pill pill-${astReport.riskLevel.toLowerCase()}`}>
                  {astReport.riskLevel}
                </span>
                <span className="ast-stmt-count text-muted">({astReport.statementsCount} statements parsed)</span>
              </div>
              <button className="dismiss-btn" onClick={() => setAstReport(null)}>Dismiss</button>
            </div>

            <div className="ast-card-warnings">
              {astReport.warnings.map((w, idx) => (
                <div key={idx} className={`ast-warn-row warn-border-${w.severity.toLowerCase()}`}>
                  <div className="warn-row-top">
                    <span className="warn-icon-title">
                      <AlertCircle size={14} />
                      <strong>{w.title}</strong>
                    </span>
                    <span className="warn-entity-tag mono">{w.affectedEntity}</span>
                  </div>
                  <p className="warn-description">{w.description}</p>
                  <div className="warn-advice">
                    <strong>Expand/Contract Guidance:</strong> {w.recommendation}
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* Execution Output Panel */}
        {result && (
          <div className={`result-panel ${result.success ? 'result-success-theme' : 'result-error-theme'}`}>
            <div className="result-header">
              <div className="result-status-group">
                {result.success ? (
                  <>
                    <CheckCircle size={16} className="text-emerald" />
                    <span className="result-status-text">Query Succeeded</span>
                    <span className="execution-badge mono">{result.executionTimeMs}ms</span>
                  </>
                ) : (
                  <>
                    <AlertTriangle size={16} className="text-rose" />
                    <span className="result-status-text text-rose">SQL Execution Error</span>
                    <span className="execution-badge execution-badge-err mono">{result.executionTimeMs}ms</span>
                  </>
                )}
              </div>
              {result.sqlState && <span className="sql-state-badge mono">SQLSTATE: {result.sqlState}</span>}
            </div>

            {result.success ? (
              result.columns && result.columns.length > 0 ? (
                <div className="result-grid-scroll">
                  <table className="styled-data-table">
                    <thead>
                      <tr>
                        {result.columns.map((c) => (
                          <th key={c}>{c}</th>
                        ))}
                      </tr>
                    </thead>
                    <tbody>
                      {result.rows.map((row, idx) => (
                        <tr key={idx}>
                          {result.columns.map((c) => (
                            <td key={c} className="mono">
                              {String(row[c] !== null && row[c] !== undefined ? row[c] : 'NULL')}
                            </td>
                          ))}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : (
                <div className="affected-rows-pill mono">
                  Rows Affected: <strong>{result.rowsAffected}</strong>
                </div>
              )
            ) : (
              <div className="error-console-box mono">
                <div className="error-prefix">POSTGRES_EXCEPTION:</div>
                <div className="error-body">{result.errorMessage}</div>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
