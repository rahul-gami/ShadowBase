import { useState } from 'react';
import { Activity, Zap, RotateCcw, AlertOctagon } from 'lucide-react';

export default function MetricsSection({
  metrics,
  activeEnvironment,
  onSimulateTraffic,
  onResetMetrics,
}) {
  const [simulating, setSimulating] = useState(false);
  const [count, setCount] = useState(10);

  const handleSimulate = async () => {
    if (!activeEnvironment) {
      alert('Please select or create an active shadow environment first.');
      return;
    }
    setSimulating(true);
    try {
      await onSimulateTraffic(activeEnvironment.id, count);
    } finally {
      setSimulating(false);
    }
  };

  const total = metrics?.totalReplayed || 0;
  const success = metrics?.successCount || 0;
  const errors = metrics?.errorCount || 0;
  const errorRate = metrics?.errorRatePercent || 0;

  return (
    <div className="card metrics-section">
      <div className="card-header">
        <div className="card-title-group">
          <Activity className="card-icon" size={18} />
          <h3>Replay Stream Metrics</h3>
        </div>
        <div className="metric-header-actions">
          <button
            className="btn btn-secondary icon-btn-sm"
            onClick={() => onResetMetrics(activeEnvironment?.id)}
            title="Reset metrics"
          >
            <RotateCcw size={13} />
            <span>Reset</span>
          </button>
        </div>
      </div>

      <div className="card-body">
        <div className="metrics-grid">
          <div className="metric-card">
            <div className="metric-label">Queries Replayed</div>
            <div className="metric-val">{total}</div>
            <div className="metric-sub">Total CDC operations</div>
          </div>

          <div className="metric-card">
            <div className="metric-label">Success Count</div>
            <div className="metric-val text-success">{success}</div>
            <div className="metric-sub">Compatible queries</div>
          </div>

          <div className="metric-card">
            <div className="metric-label">Failure Count</div>
            <div className="metric-val text-danger">{errors}</div>
            <div className="metric-sub">Breaking schema errors</div>
          </div>

          <div className="metric-card">
            <div className="metric-label">Error Rate</div>
            <div className={`metric-val ${errorRate > 0 ? 'text-danger' : 'text-success'}`}>
              {errorRate}%
            </div>
            <div className="metric-sub">Impact on live traffic</div>
          </div>
        </div>

        <div className="traffic-simulator-bar">
          <div className="sim-title">
            <Zap size={16} className="text-warning" />
            <span>Simulate Production Traffic Replay:</span>
          </div>

          <div className="sim-controls">
            <select
              className="select-count"
              value={count}
              onChange={(e) => setCount(Number(e.target.value))}
              disabled={simulating}
            >
              <option value={5}>5 queries</option>
              <option value={10}>10 queries</option>
              <option value={20}>20 queries</option>
              <option value={50}>50 queries</option>
            </select>

            <button
              className="btn btn-primary"
              onClick={handleSimulate}
              disabled={simulating || !activeEnvironment}
            >
              <Zap size={14} />
              <span>{simulating ? 'Replaying Stream...' : 'Trigger Traffic Stream'}</span>
            </button>
          </div>
        </div>

        {metrics?.latestError && (
          <div className="latest-error-alert">
            <AlertOctagon size={16} className="text-danger flex-shrink-0" />
            <div className="alert-content">
              <span className="alert-title">Latest Breaking Change Detected:</span>
              <span className="alert-msg mono">{metrics.latestError}</span>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
