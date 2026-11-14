import { Database, RefreshCw } from 'lucide-react';

export default function Header({ systemStatus, onRefresh, loading }) {
  return (
    <header className="header">
      <div className="header-left">
        <div className="brand-logo">
          <Database className="brand-icon" size={24} />
          <div className="brand-text">
            <span className="brand-title">ShadowBase</span>
            <span className="brand-badge">Zero-Downtime Sandbox</span>
          </div>
        </div>
        <div className="header-tags">
          <span className="tag">Testcontainers</span>
          <span className="tag">Debezium CDC</span>
          <span className="tag">Kafka</span>
          <span className="tag">Java 25</span>
        </div>
      </div>

      <div className="header-right">
        <div className="status-indicator">
          <div className={`status-dot ${systemStatus?.status === 'UP' ? 'online' : 'offline'}`} />
          <span>{systemStatus?.status === 'UP' ? 'Backend Online (Port 8081)' : 'Backend Connecting...'}</span>
        </div>

        <button className="btn btn-secondary icon-btn" onClick={onRefresh} disabled={loading} title="Refresh System Status">
          <RefreshCw size={14} className={loading ? 'spinning' : ''} />
          <span>Refresh</span>
        </button>
      </div>
    </header>
  );
}
