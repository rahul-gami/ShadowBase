import { Database, RefreshCw, GitFork, CheckCircle2, AlertCircle } from 'lucide-react';

export default function Header({ systemStatus, onRefresh, loading, onOpenArchitecture, activeEnv }) {
  const isUp = systemStatus?.status === 'UP';

  return (
    <header className="header-glass">
      <div className="header-glow"></div>
      <div className="header-container">
        <div className="header-left">
          <div className="brand-group">
            <div className="brand-logo-glow">
              <Database className="brand-icon" size={22} />
            </div>
            <div>
              <div className="brand-row">
                <span className="brand-name">ShadowBase</span>
                <span className="brand-version">v0.1</span>
              </div>
              <span className="brand-sub">Zero-Downtime Schema Migration Sandbox</span>
            </div>
          </div>

          <div className="header-divider"></div>

          <div className="tech-stack-pills">
            <span className="tech-pill pill-testcontainers">
              <span className="pill-dot"></span> Testcontainers
            </span>
            <span className="tech-pill pill-debezium">
              <span className="pill-dot"></span> Debezium CDC
            </span>
            <span className="tech-pill pill-kafka">
              <span className="pill-dot"></span> Kafka KRaft
            </span>
            <span className="tech-pill pill-java">
              <span className="pill-dot"></span> Java 25 & AST
            </span>
          </div>
        </div>

        <div className="header-right">
          {activeEnv && (
            <div className="active-env-pill" title={`Active Target: ${activeEnv.id}`}>
              <span className="pulse-green"></span>
              <span className="active-env-label">Active Clone:</span>
              <span className="active-env-name">{activeEnv.name}</span>
              <span className="active-env-port">:{activeEnv.port}</span>
            </div>
          )}

          <button
            className="btn btn-glass icon-btn-text"
            onClick={onOpenArchitecture}
            title="Inspect Live Architecture Pipeline"
          >
            <GitFork size={15} className="text-cyan" />
            <span>Architecture Flow</span>
          </button>

          <div className={`status-pill ${isUp ? 'status-online' : 'status-offline'}`}>
            {isUp ? (
              <>
                <span className="status-radar"></span>
                <CheckCircle2 size={13} className="text-emerald" />
                <span>Backend Online :8081</span>
              </>
            ) : (
              <>
                <AlertCircle size={13} className="text-rose" />
                <span>Connecting...</span>
              </>
            )}
          </div>

          <button
            className="btn btn-glass icon-btn-round"
            onClick={onRefresh}
            disabled={loading}
            title="Refresh System Status"
          >
            <RefreshCw size={14} className={loading ? 'spin-smooth' : ''} />
          </button>
        </div>
      </div>
    </header>
  );
}
