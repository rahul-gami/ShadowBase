import { useState } from 'react';
import {
  Plus,
  Trash2,
  Box,
  CheckCircle2,
  Copy,
  Check,
  Server,
  Sparkles,
  AlertTriangle,
  Loader2,
  StopCircle,
} from 'lucide-react';

export default function EnvironmentSection({
  environments,
  selectedEnvId,
  onSelectEnv,
  onCreateEnv,
  onDestroyEnv,
  apiError = false,
  onRetry,
}) {
  const [newEnvName, setNewEnvName] = useState('');
  const [creating, setCreating] = useState(false);
  const [copiedField, setCopiedField] = useState(null);

  const handleCreate = async (e) => {
    e.preventDefault();
    setCreating(true);
    try {
      await onCreateEnv(newEnvName || `Shadow-Postgres-Clone-${environments.length + 1}`);
      setNewEnvName('');
    } finally {
      setCreating(false);
    }
  };

  const handleCopy = (text, fieldKey, e) => {
    e.stopPropagation();
    navigator.clipboard.writeText(text);
    setCopiedField(fieldKey);
    setTimeout(() => setCopiedField(null), 2000);
  };

  const renderStatusBadge = (status) => {
    switch (status?.toUpperCase()) {
      case 'READY':
        return (
          <span className="status-badge-ready">
            <CheckCircle2 size={12} /> READY
          </span>
        );
      case 'INITIALIZING':
        return (
          <span className="status-badge-initializing">
            <Loader2 size={12} className="spin-smooth" /> INITIALIZING
          </span>
        );
      case 'FAILED':
        return (
          <span className="status-badge-failed">
            <AlertTriangle size={12} /> FAILED
          </span>
        );
      default:
        return (
          <span className="status-badge-stopped">
            <StopCircle size={12} /> {status || 'STOPPED'}
          </span>
        );
    }
  };

  return (
    <div className="glass-card env-section">
      <div className="card-top-glow"></div>
      <div className="card-header-styled">
        <div className="header-title-flex">
          <div className="icon-badge badge-blue">
            <Box size={18} />
          </div>
          <div>
            <h3>Dynamic Environments & Isolated Clones</h3>
            <p>Programmatic Dockerized PostgreSQL sandboxes via Testcontainers Java API</p>
          </div>
        </div>
        <div className="header-meta-flex">
          <span className="live-pill">
            <span className="pulse-blue"></span>
            {environments.length} Active {environments.length === 1 ? 'Clone' : 'Clones'}
          </span>
        </div>
      </div>

      <div className="card-content">
        <form onSubmit={handleCreate} className="create-env-bar">
          <div className="input-group">
            <Server size={16} className="input-icon text-muted" />
            <input
              type="text"
              className="styled-input"
              placeholder="Give your shadow environment a name (e.g. Test-Migration-Clone-1)..."
              value={newEnvName}
              onChange={(e) => setNewEnvName(e.target.value)}
              disabled={creating || apiError}
            />
          </div>
          <button type="submit" className="btn btn-emerald glow-emerald" disabled={creating || apiError}>
            {creating ? (
              <>
                <Sparkles size={16} className="spin-smooth" />
                <span>Virtualizing Sandbox Container...</span>
              </>
            ) : (
              <>
                <Plus size={16} />
                <span>Spin Up Shadow DB</span>
              </>
            )}
          </button>
        </form>

        {apiError ? (
          <div className="api-error-card">
            <AlertTriangle size={36} className="text-rose" />
            <h4>Backend Service Disconnected</h4>
            <p>Cannot reach ShadowBase API at http://localhost:8081. Verify that the Spring Boot backend server is active and accessible.</p>
            {onRetry && (
              <button type="button" className="btn btn-glass-sm" onClick={onRetry}>
                Retry Connection
              </button>
            )}
          </div>
        ) : environments.length === 0 ? (
          <div className="empty-sandbox-card">
            <div className="empty-visual">
              <Box size={44} className="text-cyan empty-box-anim" />
              <div className="empty-rings"></div>
            </div>
            <h4>No Active Shadow Databases</h4>
            <p>Click "Spin Up Shadow DB" above to dynamically provision an isolated PostgreSQL 17 container initialized with base schema.</p>
            <div className="quick-start-buttons">
              <button
                type="button"
                className="btn btn-glass-sm"
                onClick={() => onCreateEnv('Shadow-Staging-Sandbox')}
                disabled={creating}
              >
                Launch "Shadow-Staging-Sandbox"
              </button>
            </div>
          </div>
        ) : (
          <div className="env-cards-grid">
            {environments.map((env) => {
              const isSelected = env.id === selectedEnvId;
              const tables = env.tables || [];
              const hasUsers = tables.includes('users');
              const hasProfiles = tables.includes('user_profiles');
              const historyCount = env.migrationHistory?.length || (env.migrationApplied ? 1 : 0);

              let migrationStateLabel = 'Baseline Schema Active';
              let migrationStateClass = 'state-baseline';

              if (historyCount > 0) {
                if (hasUsers && !hasProfiles) {
                  migrationStateLabel = `Merged (${historyCount} applied, user_profiles dropped)`;
                  migrationStateClass = 'state-merged';
                } else {
                  migrationStateLabel = `Custom Schema (${historyCount} applied)`;
                  migrationStateClass = 'state-custom';
                }
              } else if (hasUsers && !hasProfiles) {
                migrationStateLabel = 'Tables Merged (user_profiles dropped)';
                migrationStateClass = 'state-merged';
              }

              return (
                <div
                  key={env.id}
                  className={`env-item-card ${isSelected ? 'selected-glow' : ''}`}
                  onClick={() => onSelectEnv(env.id)}
                >
                  <div className="env-item-header">
                    <div className="env-item-identity">
                      <div className="env-name-row">
                        <span className="env-item-name">{env.name}</span>
                        {isSelected && <span className="active-tag">Active Target</span>}
                      </div>
                      <span className="env-item-id mono">{env.id}</span>
                    </div>

                    <div className="env-item-actions">
                      {renderStatusBadge(env.status)}
                      <button
                        className="btn-delete-card"
                        title="Teardown & Clean Container"
                        onClick={(e) => {
                          e.stopPropagation();
                          if (confirm(`Teardown and destroy isolated container for ${env.name}?`)) {
                            onDestroyEnv(env.id);
                          }
                        }}
                      >
                        <Trash2 size={14} />
                      </button>
                    </div>
                  </div>

                  {env.initializationError && (
                    <div className="initialization-error-banner" title={env.initializationError}>
                      <AlertTriangle size={12} />
                      <span className="mono truncate">{env.initializationError}</span>
                    </div>
                  )}

                  <div className="env-item-body">
                    <div className="meta-row">
                      <span className="meta-label">Endpoint:</span>
                      <div className="meta-value-group">
                        <span className="meta-val mono">{env.host}:{env.port}</span>
                        <button
                          className="copy-tiny-btn"
                          onClick={(e) => handleCopy(`${env.host}:${env.port}`, `endpoint-${env.id}`, e)}
                          title="Copy host and port"
                        >
                          {copiedField === `endpoint-${env.id}` ? <Check size={12} className="text-emerald" /> : <Copy size={12} />}
                        </button>
                      </div>
                    </div>

                    <div className="meta-row">
                      <span className="meta-label">Container ID:</span>
                      <span className="meta-val mono text-muted">{env.containerId?.substring(0, 12) || 'N/A'}</span>
                    </div>

                    <div className="meta-row">
                      <span className="meta-label">Migration State:</span>
                      <span className={`meta-val ${migrationStateClass}`}>
                        {migrationStateLabel}
                      </span>
                    </div>
                  </div>

                  <div className="env-item-footer">
                    <span className="footer-label">Introspected Schema:</span>
                    <div className="schema-pill-list">
                      {(env.tables || []).map((t) => (
                        <span
                          key={t}
                          className={`schema-pill ${t === 'user_profiles' ? 'pill-profile-alert' : 'pill-user-safe'}`}
                        >
                          {t}
                        </span>
                      ))}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
