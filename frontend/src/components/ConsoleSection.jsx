import { useState } from 'react';
import { Terminal, AlertCircle } from 'lucide-react';

export default function ConsoleSection({ events }) {
  const [filter, setFilter] = useState('ALL'); // ALL, ERROR, SUCCESS

  const filteredEvents = events.filter((e) => {
    if (filter === 'ALL') return true;
    return e.status === filter;
  });

  return (
    <div className="card console-section">
      <div className="card-header">
        <div className="card-title-group">
          <Terminal className="card-icon" size={18} />
          <h3>Live Replay Console & SQL Exception Stream</h3>
        </div>
        <div className="console-filters">
          <button
            className={`filter-btn ${filter === 'ALL' ? 'active' : ''}`}
            onClick={() => setFilter('ALL')}
          >
            All ({events.length})
          </button>
          <button
            className={`filter-btn filter-error ${filter === 'ERROR' ? 'active' : ''}`}
            onClick={() => setFilter('ERROR')}
          >
            Errors ({events.filter((e) => e.status === 'ERROR').length})
          </button>
          <button
            className={`filter-btn filter-success ${filter === 'SUCCESS' ? 'active' : ''}`}
            onClick={() => setFilter('SUCCESS')}
          >
            Success ({events.filter((e) => e.status === 'SUCCESS').length})
          </button>
        </div>
      </div>

      <div className="card-body console-body">
        {filteredEvents.length === 0 ? (
          <div className="empty-console">
            <Terminal size={32} className="empty-icon" />
            <p>No queries replayed in this session yet.</p>
            <span>Trigger production traffic simulation above to watch the stream replayer in real-time.</span>
          </div>
        ) : (
          <div className="console-stream">
            {filteredEvents.map((event) => {
              const isError = event.status === 'ERROR';
              const timeStr = event.timestamp
                ? new Date(event.timestamp).toLocaleTimeString()
                : '';

              return (
                <div key={event.id} className={`console-row ${isError ? 'row-error' : 'row-success'}`}>
                  <div className="row-meta">
                    <span className="row-time">{timeStr}</span>
                    <span className={`row-badge ${isError ? 'badge-error' : 'badge-success'}`}>
                      {event.status}
                    </span>
                    <span className="row-op">{event.operation}</span>
                    <span className="row-table">{event.table}</span>
                    <span className="row-duration">{event.executionTimeMs}ms</span>
                  </div>

                  <div className="row-sql mono">{event.sql}</div>

                  {isError && (
                    <div className="row-error-details mono">
                      <AlertCircle size={14} className="text-danger flex-shrink-0" />
                      <span>{event.errorMessage}</span>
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
