import { useState } from 'react';
import { Plus, Trash2, Box, CheckCircle2 } from 'lucide-react';

export default function EnvironmentSection({
  environments,
  selectedEnvId,
  onSelectEnv,
  onCreateEnv,
  onDestroyEnv,
}) {
  const [newEnvName, setNewEnvName] = useState('');
  const [creating, setCreating] = useState(false);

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

  return (
    <div className="card environment-section">
      <div className="card-header">
        <div className="card-title-group">
          <Box className="card-icon" size={18} />
          <h3>Dynamic Environments (Testcontainers API)</h3>
        </div>
        <span className="count-pill">{environments.length} Active</span>
      </div>

      <div className="card-body">
        <form onSubmit={handleCreate} className="create-env-form">
          <input
            type="text"
            className="input"
            placeholder="Environment name (e.g. Shadow-Test-Clone-1)"
            value={newEnvName}
            onChange={(e) => setNewEnvName(e.target.value)}
            disabled={creating}
          />
          <button type="submit" className="btn btn-primary" disabled={creating}>
            <Plus size={16} />
            <span>{creating ? 'Spawning Container...' : 'Spin Up Shadow DB'}</span>
          </button>
        </form>

        {environments.length === 0 ? (
          <div className="empty-state">
            <Box size={36} className="empty-icon" />
            <p>No active shadow database containers.</p>
            <span>Click "Spin Up Shadow DB" to programmatically launch an isolated PostgreSQL container.</span>
          </div>
        ) : (
          <div className="env-grid">
            {environments.map((env) => {
              const isSelected = env.id === selectedEnvId;
              return (
                <div
                  key={env.id}
                  className={`env-card ${isSelected ? 'selected' : ''}`}
                  onClick={() => onSelectEnv(env.id)}
                >
                  <div className="env-header">
                    <div className="env-title">
                      <span className="env-name">{env.name}</span>
                      <span className="env-id">{env.id}</span>
                    </div>
                    <div className="env-actions">
                      <span className="badge badge-success">
                        <CheckCircle2 size={12} /> {env.status}
                      </span>
                      <button
                        className="btn-danger-icon"
                        title="Destroy Container"
                        onClick={(e) => {
                          e.stopPropagation();
                          if (confirm(`Destroy container for ${env.name}?`)) {
                            onDestroyEnv(env.id);
                          }
                        }}
                      >
                        <Trash2 size={14} />
                      </button>
                    </div>
                  </div>

                  <div className="env-details">
                    <div className="detail-row">
                      <span className="detail-label">Host / Port:</span>
                      <span className="detail-value">{env.host}:{env.port}</span>
                    </div>
                    <div className="detail-row">
                      <span className="detail-label">Container:</span>
                      <span className="detail-value mono">{env.containerId?.substring(0, 12)}</span>
                    </div>
                    <div className="detail-row">
                      <span className="detail-label">Database:</span>
                      <span className="detail-value">{env.databaseName}</span>
                    </div>
                    <div className="detail-row">
                      <span className="detail-label">Migration:</span>
                      <span className={`detail-value ${env.migrationApplied ? 'text-warning' : 'text-muted'}`}>
                        {env.migrationApplied ? 'Tables Merged (user_profiles dropped)' : 'Baseline Schema'}
                      </span>
                    </div>
                  </div>

                  <div className="env-tables">
                    <span className="tables-label">Tables ({env.tables?.length || 0}):</span>
                    <div className="table-pills">
                      {(env.tables || []).map((t) => (
                        <span key={t} className={`table-pill ${t === 'user_profiles' ? 'pill-profile' : ''}`}>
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
