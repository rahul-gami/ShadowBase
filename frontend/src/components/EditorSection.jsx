import { useState } from 'react';
import Editor from '@monaco-editor/react';
import { Play, GitMerge, FileCode, CheckCircle, AlertTriangle } from 'lucide-react';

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
  const [result, setResult] = useState(null);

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

  const loadSample = (type) => {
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
    <div className="card editor-section">
      <div className="card-header">
        <div className="card-title-group">
          <FileCode className="card-icon" size={18} />
          <h3>Monaco SQL Migration & Query Console</h3>
        </div>
        <div className="preset-buttons">
          <button className="preset-btn" onClick={() => loadSample('merge')}>Preset: Table Merge</button>
          <button className="preset-btn" onClick={() => loadSample('legacy')}>Preset: Legacy Write</button>
          <button className="preset-btn" onClick={() => loadSample('query')}>Preset: Inspect Users</button>
        </div>
      </div>

      <div className="card-body editor-body">
        <div className="editor-container">
          <Editor
            height="260px"
            defaultLanguage="sql"
            theme="vs-dark"
            value={sql}
            onChange={(val) => setSql(val || '')}
            options={{
              minimap: { enabled: false },
              fontSize: 13,
              lineNumbers: 'on',
              scrollBeyondLastLine: false,
              automaticLayout: true,
              wordWrap: 'on',
            }}
          />
        </div>

        <div className="editor-controls">
          <div className="target-indicator">
            <span className="target-label">Target Container:</span>
            <span className="target-val">
              {activeEnvironment ? `${activeEnvironment.name} (${activeEnvironment.host}:${activeEnvironment.port})` : 'No environment selected'}
            </span>
          </div>

          <div className="editor-buttons">
            <button
              className="btn btn-secondary"
              onClick={handleRun}
              disabled={running || !activeEnvironment}
              title="Execute SQL against isolated shadow container"
            >
              <Play size={14} />
              <span>Execute Query</span>
            </button>
            <button
              className="btn btn-warning"
              onClick={handleMigrate}
              disabled={running || !activeEnvironment}
              title="Apply Table Merge Migration"
            >
              <GitMerge size={14} />
              <span>Apply Migration to Shadow DB</span>
            </button>
          </div>
        </div>

        {result && (
          <div className={`query-output ${result.success ? 'output-success' : 'output-error'}`}>
            <div className="output-header">
              <div className="output-status">
                {result.success ? (
                  <>
                    <CheckCircle size={16} className="text-success" />
                    <span>Query Executed Successfully ({result.executionTimeMs}ms)</span>
                  </>
                ) : (
                  <>
                    <AlertTriangle size={16} className="text-danger" />
                    <span>SQL Execution Error ({result.executionTimeMs}ms)</span>
                  </>
                )}
              </div>
              {result.sqlState && <span className="sql-state">SQLSTATE: {result.sqlState}</span>}
            </div>

            {result.success ? (
              result.columns && result.columns.length > 0 ? (
                <div className="table-responsive">
                  <table className="result-table">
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
                            <td key={c}>{String(row[c] !== null && row[c] !== undefined ? row[c] : 'NULL')}</td>
                          ))}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : (
                <div className="output-text">Rows affected: {result.rowsAffected}</div>
              )
            ) : (
              <div className="error-message mono">{result.errorMessage}</div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}
