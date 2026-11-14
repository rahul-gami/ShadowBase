import { X, Database, ArrowRight, ShieldCheck, Cpu, GitFork, Radio, AlertTriangle } from 'lucide-react';

export default function ArchitectureModal({ isOpen, onClose, activeEnv, metrics }) {
  if (!isOpen) return null;

  const hasErrors = (metrics?.errorCount || 0) > 0;

  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal-content" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <div className="modal-title-group">
            <GitFork size={20} className="text-cyan" />
            <div>
              <h3>ShadowBase System Architecture & Live Pipeline</h3>
              <p>Zero-downtime schema verification dataflow in real time</p>
            </div>
          </div>
          <button className="modal-close-btn" onClick={onClose}>
            <X size={18} />
          </button>
        </div>

        <div className="modal-body">
          <div className="pipeline-flow">
            {/* Step 1: Production DB */}
            <div className="pipeline-node node-prod">
              <div className="node-icon-wrapper">
                <Database size={24} className="node-icon text-emerald" />
                <span className="live-dot pulse-emerald"></span>
              </div>
              <div className="node-badge">Source DB</div>
              <h4>Production DB</h4>
              <p>PostgreSQL 17 (WAL Logical)</p>
              <div className="node-meta">port 5433 &bull; live traffic</div>
            </div>

            <div className="pipeline-connector">
              <div className="beam active-beam"></div>
              <ArrowRight size={18} className="text-muted" />
            </div>

            {/* Step 2: Debezium CDC */}
            <div className="pipeline-node node-cdc">
              <div className="node-icon-wrapper">
                <Radio size={24} className="node-icon text-cyan" />
                <span className="live-dot pulse-cyan"></span>
              </div>
              <div className="node-badge">CDC Engine</div>
              <h4>Debezium Connect</h4>
              <p>Captures INSERT / UPDATE</p>
              <div className="node-meta">JSON Serialization</div>
            </div>

            <div className="pipeline-connector">
              <div className="beam active-beam"></div>
              <ArrowRight size={18} className="text-muted" />
            </div>

            {/* Step 3: Kafka */}
            <div className="pipeline-node node-kafka">
              <div className="node-icon-wrapper">
                <Cpu size={24} className="node-icon text-indigo" />
                <span className="live-dot pulse-indigo"></span>
              </div>
              <div className="node-badge">Event Broker</div>
              <h4>Apache Kafka (KRaft)</h4>
              <p>Distributed Change Stream</p>
              <div className="node-meta">port 9092 &bull; zero-copy</div>
            </div>

            <div className="pipeline-connector">
              <div className="beam active-beam"></div>
              <ArrowRight size={18} className="text-muted" />
            </div>

            {/* Step 4: Stream Replayer */}
            <div className="pipeline-node node-replayer">
              <div className="node-icon-wrapper">
                <ShieldCheck size={24} className="node-icon text-blue" />
                <span className="live-dot pulse-blue"></span>
              </div>
              <div className="node-badge">Orchestrator</div>
              <h4>Stream Replayer</h4>
              <p>Java Stream API & AST</p>
              <div className="node-meta">{metrics?.totalReplayed || 0} queries handled</div>
            </div>

            <div className="pipeline-connector">
              <div className={`beam ${hasErrors ? 'danger-beam' : 'active-beam'}`}></div>
              <ArrowRight size={18} className={hasErrors ? 'text-rose' : 'text-muted'} />
            </div>

            {/* Step 5: Shadow Container */}
            <div className={`pipeline-node node-shadow ${hasErrors ? 'node-error-state' : ''}`}>
              <div className="node-icon-wrapper">
                {hasErrors ? (
                  <AlertTriangle size={24} className="node-icon text-rose" />
                ) : (
                  <Database size={24} className="node-icon text-cyan" />
                )}
                <span className={`live-dot ${hasErrors ? 'pulse-rose' : 'pulse-cyan'}`}></span>
              </div>
              <div className={`node-badge ${hasErrors ? 'badge-rose' : ''}`}>
                {hasErrors ? 'Breaking Trap' : 'Isolated Clone'}
              </div>
              <h4>Shadow DB (Docker)</h4>
              <p>{activeEnv ? `${activeEnv.name}` : 'Testcontainers Postgres'}</p>
              <div className="node-meta">
                {activeEnv ? `Port ${activeEnv.port}` : 'Waiting for clone'}
              </div>
            </div>
          </div>

          <div className="pipeline-summary-card">
            <div className="summary-col">
              <span className="summary-label">Isolation Guarantee:</span>
              <span className="summary-val text-emerald">100% Isolated Docker Sandbox</span>
            </div>
            <div className="summary-col">
              <span className="summary-label">Targeted Migration:</span>
              <span className="summary-val">Consolidate users & user_profiles (Two-Table Merge)</span>
            </div>
            <div className="summary-col">
              <span className="summary-label">Safety Status:</span>
              <span className={`summary-val ${hasErrors ? 'text-rose' : 'text-emerald'}`}>
                {hasErrors ? 'Breaking Changes Intercepted Before Production!' : 'Replay Stream Healthy'}
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
