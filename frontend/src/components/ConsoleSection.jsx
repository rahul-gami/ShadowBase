import { useState } from 'react';
import { Terminal, AlertCircle, Search, Copy, Check } from 'lucide-react';

export default function ConsoleSection({ events }) {
  const [filter, setFilter] = useState('ALL'); // ALL, ERROR, SUCCESS
  const [searchQuery, setSearchQuery] = useState('');
  const [copiedId, setCopiedId] = useState(null);

  const errorCount = events.filter((e) => e.status === 'ERROR').length;
  const successCount = events.filter((e) => e.status === 'SUCCESS').length;

  const filteredEvents = events.filter((e) => {
    if (filter === 'ERROR' && e.status !== 'ERROR') return false;
    if (filter === 'SUCCESS' && e.status !== 'SUCCESS') return false;
    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase();
      const sqlMatch = e.sql?.toLowerCase().includes(q);
      const tableMatch = e.table?.toLowerCase().includes(q);
      const errMatch = e.errorMessage?.toLowerCase().includes(q);
      return sqlMatch || tableMatch || errMatch;
    }
    return true;
  });

  const handleCopySql = (sql, id, e) => {
    e.stopPropagation();
    navigator.clipboard.writeText(sql);
    setCopiedId(id);
    setTimeout(() => setCopiedId(null), 2000);
  };

  return (
    <div className="glass-card console-section-wrapper">
      <div className="card-top-glow glow-indigo-bar"></div>
      
      <div className="card-header-styled">
        <div className="header-title-flex">
          <div className="icon-badge badge-indigo">
            <Terminal size={18} />
          </div>
          <div>
            <h3>Live Replay Console & SQL Exception Stream</h3>
            <p>Real-time transaction stream intercepted and evaluated on shadow database</p>
          </div>
        </div>

        <div className="console-toolbar">
          <div className="console-search-box">
            <Search size={14} className="text-muted" />
            <input
              type="text"
              placeholder="Search SQL query, table, or error..."
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              className="console-search-input"
            />
          </div>

          <div className="filter-pill-group">
            <button
              className={`filter-pill ${filter === 'ALL' ? 'filter-active' : ''}`}
              onClick={() => setFilter('ALL')}
            >
              All ({events.length})
            </button>
            <button
              className={`filter-pill pill-err ${filter === 'ERROR' ? 'filter-err-active' : ''}`}
              onClick={() => setFilter('ERROR')}
            >
              {errorCount > 0 && <span className="pulse-rose"></span>}
              Errors ({errorCount})
            </button>
            <button
              className={`filter-pill pill-succ ${filter === 'SUCCESS' ? 'filter-succ-active' : ''}`}
              onClick={() => setFilter('SUCCESS')}
            >
              Success ({successCount})
            </button>
          </div>
        </div>
      </div>

      <div className="card-content console-content-box">
        {filteredEvents.length === 0 ? (
          <div className="empty-console-display">
            <Terminal size={36} className="text-muted empty-term-icon" />
            <h4>No Replayed Queries in Stream</h4>
            <p>Trigger a production traffic burst above to observe queries and exceptions streaming live into this console.</p>
          </div>
        ) : (
          <div className="console-terminal-stream">
            {filteredEvents.map((event) => {
              const isError = event.status === 'ERROR';
              const timeStr = event.timestamp
                ? new Date(event.timestamp).toLocaleTimeString()
                : '';

              return (
                <div
                  key={event.id}
                  className={`terminal-log-entry ${isError ? 'entry-error-glow' : 'entry-success'}`}
                >
                  <div className="entry-header-row">
                    <div className="entry-badges">
                      <span className="entry-time mono">{timeStr}</span>
                      <span className={`status-pill-small ${isError ? 'pill-status-err' : 'pill-status-ok'}`}>
                        {event.status}
                      </span>
                      <span className={`op-pill op-${event.operation?.toLowerCase()}`}>
                        {event.operation}
                      </span>
                      <span className="table-pill mono">{event.table}</span>
                    </div>

                    <div className="entry-right-meta">
                      <span className="entry-duration mono">{event.executionTimeMs}ms</span>
                      <button
                        className="btn-copy-entry"
                        onClick={(e) => handleCopySql(event.sql, event.id, e)}
                        title="Copy SQL Query"
                      >
                        {copiedId === event.id ? <Check size={12} className="text-emerald" /> : <Copy size={12} />}
                      </button>
                    </div>
                  </div>

                  <div className="entry-query-text mono">{event.sql}</div>

                  {isError && (
                    <div className="entry-error-box mono">
                      <AlertCircle size={14} className="text-rose flex-shrink-0" />
                      <div className="error-text-content">
                        <strong>POSTGRESQL_ERROR:</strong> {event.errorMessage}
                      </div>
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
