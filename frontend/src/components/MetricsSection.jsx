import { useState } from 'react';
import { Activity, Zap, RotateCcw, AlertOctagon, TrendingUp, Flame, ShieldCheck } from 'lucide-react';

export default function MetricsSection({
  metrics,
  activeEnvironment,
  onSimulateTraffic,
  onResetMetrics,
}) {
  const [simulating, setSimulating] = useState(false);
  const [burstCount, setBurstCount] = useState(10);

  const handleSimulate = async (count) => {
    if (!activeEnvironment) {
      alert('Please select or create an active shadow environment first.');
      return;
    }
    const targetCount = count || burstCount;
    setSimulating(true);
    try {
      await onSimulateTraffic(activeEnvironment.id, targetCount);
    } finally {
      setSimulating(false);
    }
  };

  const total = metrics?.totalReplayed || 0;
  const success = metrics?.successCount || 0;
  const errors = metrics?.errorCount || 0;
  const errorRate = metrics?.errorRatePercent || 0;

  return (
    <div className="glass-card metrics-section-wrapper">
      <div className="card-top-glow glow-emerald-bar"></div>
      
      <div className="card-header-styled">
        <div className="header-title-flex">
          <div className="icon-badge badge-emerald">
            <Activity size={18} />
          </div>
          <div>
            <h3>CDC Stream Replay & Metrics</h3>
            <p>Live transaction replay observability on shadow database</p>
          </div>
        </div>
        <button
          className="btn-icon-label"
          onClick={() => onResetMetrics(activeEnvironment?.id)}
          title="Reset replay metrics"
        >
          <RotateCcw size={13} />
          <span>Reset</span>
        </button>
      </div>

      <div className="card-content metrics-body">
        {/* Metric Cards Grid */}
        <div className="metric-tiles-grid">
          <div className="metric-tile tile-total">
            <div className="tile-top">
              <span className="tile-title">Queries Replayed</span>
              <Activity size={16} className="text-cyan" />
            </div>
            <div className="tile-number mono">{total}</div>
            <div className="tile-bar-bg">
              <div
                className="tile-bar-fill bar-cyan"
                style={{ width: `${Math.min(100, total * 2)}%` }}
              ></div>
            </div>
            <span className="tile-subtext">Captured transactions</span>
          </div>

          <div className="metric-tile tile-success">
            <div className="tile-top">
              <span className="tile-title">Compatible (Success)</span>
              <ShieldCheck size={16} className="text-emerald" />
            </div>
            <div className="tile-number text-emerald mono">{success}</div>
            <div className="tile-bar-bg">
              <div
                className="tile-bar-fill bar-emerald"
                style={{ width: total > 0 ? `${(success / total) * 100}%` : '0%' }}
              ></div>
            </div>
            <span className="tile-subtext">Executed without errors</span>
          </div>

          <div className="metric-tile tile-errors">
            <div className="tile-top">
              <span className="tile-title">Breaking Errors</span>
              <Flame size={16} className="text-rose" />
            </div>
            <div className="tile-number text-rose mono">{errors}</div>
            <div className="tile-bar-bg">
              <div
                className="tile-bar-fill bar-rose"
                style={{ width: total > 0 ? `${(errors / total) * 100}%` : '0%' }}
              ></div>
            </div>
            <span className="tile-subtext">Caught breaking queries</span>
          </div>

          <div className="metric-tile tile-rate">
            <div className="tile-top">
              <span className="tile-title">Error Rate</span>
              <TrendingUp size={16} className={errorRate > 0 ? 'text-rose' : 'text-emerald'} />
            </div>
            <div className={`tile-number mono ${errorRate > 0 ? 'text-rose' : 'text-emerald'}`}>
              {errorRate}%
            </div>
            <div className="tile-bar-bg">
              <div
                className={`tile-bar-fill ${errorRate > 0 ? 'bar-rose' : 'bar-emerald'}`}
                style={{ width: `${Math.min(100, errorRate)}%` }}
              ></div>
            </div>
            <span className="tile-subtext">Live traffic blast radius</span>
          </div>
        </div>

        {/* Traffic Stream Simulator Bar */}
        <div className="traffic-simulator-card">
          <div className="sim-header-row">
            <div className="sim-title-group">
              <Zap size={16} className="text-amber" />
              <span className="sim-heading">Simulate Production Traffic Replay</span>
            </div>
            {simulating && (
              <span className="sim-live-badge">
                <span className="pulse-amber"></span> Replaying stream...
              </span>
            )}
          </div>

          <p className="sim-desc">
            Injects realistic production transactions (`users` + `user_profiles`) into the shadow DB to verify if the migration breaks client queries.
          </p>

          <div className="sim-actions-row">
            <div className="burst-selector-pills">
              {[5, 10, 20, 50].map((c) => (
                <button
                  key={c}
                  className={`burst-pill ${burstCount === c ? 'burst-active' : ''}`}
                  onClick={() => setBurstCount(c)}
                  disabled={simulating}
                >
                  {c} queries
                </button>
              ))}
            </div>

            <button
              className="btn btn-cyan glow-cyan"
              onClick={() => handleSimulate(burstCount)}
              disabled={simulating || !activeEnvironment}
            >
              <Zap size={15} />
              <span>{simulating ? 'Streaming...' : `Replay ${burstCount} Queries`}</span>
            </button>
          </div>
        </div>

        {/* High-Impact Breaking Change Banner */}
        {metrics?.latestError && (
          <div className="breaking-alert-banner">
            <div className="alert-icon-col">
              <AlertOctagon size={20} className="text-rose alert-pulse-anim" />
            </div>
            <div className="alert-content-col">
              <div className="alert-heading-row">
                <span className="alert-label">BREAKING SCHEMA CHANGE DETECTED</span>
                <span className="alert-time mono">{new Date(metrics.lastReplayedAt).toLocaleTimeString()}</span>
              </div>
              <div className="alert-text mono">{metrics.latestError}</div>
              <div className="alert-impact-note">
                <strong>Impact:</strong> Production services querying dropped columns or tables will immediately fail if this migration is applied to production.
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
