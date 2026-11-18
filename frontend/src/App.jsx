import { useState, useEffect, useCallback, useRef } from 'react';
import Header from './components/Header';
import EnvironmentSection from './components/EnvironmentSection';
import EditorSection from './components/EditorSection';
import MetricsSection from './components/MetricsSection';
import ConsoleSection from './components/ConsoleSection';
import ArchitectureModal from './components/ArchitectureModal';
import { api } from './api/client';
import './App.css';

export default function App() {
  const [environments, setEnvironments] = useState([]);
  const [selectedEnvId, setSelectedEnvId] = useState(null);
  const [metrics, setMetrics] = useState(null);
  const [events, setEvents] = useState([]);
  const [systemStatus, setSystemStatus] = useState(null);
  const [loading, setLoading] = useState(false);
  const [isArchOpen, setIsArchOpen] = useState(false);
  const [apiError, setApiError] = useState(false);

  const selectedEnvIdRef = useRef(selectedEnvId);
  useEffect(() => {
    selectedEnvIdRef.current = selectedEnvId;
  }, [selectedEnvId]);

  const refreshEnvironments = useCallback(async () => {
    try {
      const [status, envs] = await Promise.all([
        api.getSystemStatus().catch(() => ({ status: 'DOWN' })),
        api.listEnvironments().catch(() => null),
      ]);
      setSystemStatus(status);

      if (envs === null) {
        setApiError(true);
        return;
      }

      setEnvironments(envs);
      setApiError(false);

      if (envs.length > 0) {
        setSelectedEnvId((current) => {
          if (!current || !envs.some((e) => e.id === current)) {
            return envs[0].id;
          }
          return current;
        });
      } else {
        setSelectedEnvId(null);
      }
    } catch (err) {
      console.warn('Backend connection unavailable:', err);
      setSystemStatus({ status: 'DOWN' });
      setApiError(true);
    }
  }, []);

  const refreshMetricsAndEvents = useCallback(async (envId) => {
    if (!envId) return;
    try {
      const [m, ev] = await Promise.all([
        api.getMetrics(envId).catch(() => null),
        api.getEvents(envId, 50).catch(() => []),
      ]);
      if (m) setMetrics(m);
      if (ev) setEvents(ev);
    } catch (err) {
      console.warn('Metrics polling error for env', envId, err);
    }
  }, []);

  // Periodic polling & initial load
  useEffect(() => {
    let ignore = false;

    const poll = async () => {
      try {
        const [status, envs] = await Promise.all([
          api.getSystemStatus().catch(() => ({ status: 'DOWN' })),
          api.listEnvironments().catch(() => null),
        ]);

        if (ignore) return;

        setSystemStatus(status);

        if (envs === null) {
          setApiError(true);
        } else {
          setEnvironments(envs);
          setApiError(false);
          if (envs.length > 0) {
            setSelectedEnvId((current) => (!current || !envs.some((e) => e.id === current) ? envs[0].id : current));
          } else {
            setSelectedEnvId(null);
          }
        }

        const currentId = selectedEnvIdRef.current;
        if (currentId && !ignore) {
          const [m, ev] = await Promise.all([
            api.getMetrics(currentId).catch(() => null),
            api.getEvents(currentId, 50).catch(() => []),
          ]);
          if (!ignore) {
            if (m) setMetrics(m);
            if (ev) setEvents(ev);
          }
        }
      } catch (err) {
        if (!ignore) {
          console.warn('Poll error:', err);
          setApiError(true);
        }
      }
    };

    poll();
    const intervalId = setInterval(poll, 3500);

    return () => {
      ignore = true;
      clearInterval(intervalId);
    };
  }, []);

  // Fetch metrics immediately on manual env switch
  useEffect(() => {
    if (!selectedEnvId) return;
    let ignore = false;

    Promise.all([
      api.getMetrics(selectedEnvId).catch(() => null),
      api.getEvents(selectedEnvId, 50).catch(() => []),
    ]).then(([m, ev]) => {
      if (!ignore) {
        if (m) setMetrics(m);
        if (ev) setEvents(ev);
      }
    });

    return () => {
      ignore = true;
    };
  }, [selectedEnvId]);

  const handleCreateEnvironment = async (name) => {
    setLoading(true);
    try {
      const newEnv = await api.createEnvironment(name);
      await refreshEnvironments();
      setSelectedEnvId(newEnv.id);
    } catch (err) {
      alert(`Error creating environment: ${err.message}`);
    } finally {
      setLoading(false);
    }
  };

  const handleDestroyEnvironment = async (id) => {
    setLoading(true);
    try {
      await api.destroyEnvironment(id);
      await refreshEnvironments();
      if (selectedEnvId === id) {
        setSelectedEnvId(null);
        setMetrics(null);
        setEvents([]);
      }
    } catch (err) {
      alert(`Error destroying environment: ${err.message}`);
    } finally {
      setLoading(false);
    }
  };

  const handleExecuteQuery = async (id, sql) => {
    const res = await api.executeQuery(id, sql);
    await refreshEnvironments();
    await refreshMetricsAndEvents(id);
    return res;
  };

  const handleApplyMigration = async (id, sql) => {
    const res = await api.applyMigration(id, sql);
    await refreshEnvironments();
    await refreshMetricsAndEvents(id);
    return res;
  };

  const handleSimulateTraffic = async (id, count) => {
    const res = await api.simulateTraffic(id, count);
    if (res.metrics) setMetrics(res.metrics);
    if (res.recentEvents) {
      setEvents((prev) => [...res.recentEvents, ...prev].slice(0, 50));
    }
    await refreshMetricsAndEvents(id);
    return res;
  };

  const handleResetMetrics = async (id) => {
    await api.resetMetrics(id);
    await refreshMetricsAndEvents(id);
  };

  const activeEnvironment = environments.find((e) => e.id === selectedEnvId) || null;

  return (
    <div className="app-shell">
      {/* Background Ambient Glows */}
      <div className="ambient-glow glow-top-left"></div>
      <div className="ambient-glow glow-top-right"></div>
      <div className="ambient-glow glow-center"></div>

      <Header
        systemStatus={systemStatus}
        onRefresh={refreshEnvironments}
        loading={loading}
        onOpenArchitecture={() => setIsArchOpen(true)}
        activeEnv={activeEnvironment}
      />

      <main className="main-viewport">
        {/* Dynamic Environments Section */}
        <section className="viewport-row">
          <EnvironmentSection
            environments={environments}
            selectedEnvId={selectedEnvId}
            onSelectEnv={setSelectedEnvId}
            onCreateEnv={handleCreateEnvironment}
            onDestroyEnv={handleDestroyEnvironment}
            apiError={apiError}
            onRetry={refreshEnvironments}
          />
        </section>

        {/* Workbench: Monaco Editor + Live Metrics */}
        <section className="viewport-grid">
          <div className="grid-left-col">
            <EditorSection
              activeEnvironment={activeEnvironment}
              onExecuteQuery={handleExecuteQuery}
              onApplyMigration={handleApplyMigration}
            />
          </div>

          <div className="grid-right-col">
            <MetricsSection
              metrics={metrics}
              activeEnvironment={activeEnvironment}
              onSimulateTraffic={handleSimulateTraffic}
              onResetMetrics={handleResetMetrics}
            />
          </div>
        </section>

        {/* Live Terminal & Exception Stream */}
        <section className="viewport-row">
          <ConsoleSection events={events} />
        </section>
      </main>

      <footer className="footer-glass">
        <div className="footer-left">
          <span className="footer-copy">
            <strong>ShadowBase</strong> &bull; Zero-Downtime Schema Migration Sandbox &bull; Infotact Solutions Project 3
          </span>
        </div>
        <div className="footer-right">
          <span className="footer-badge">Docker Testcontainers 1.20</span>
          <span className="footer-badge">Debezium CDC + Kafka</span>
          <span className="footer-badge">JSqlParser AST</span>
          <span className="footer-badge">React 19 & Monaco</span>
        </div>
      </footer>

      {/* Interactive System Architecture Pipeline Modal */}
      <ArchitectureModal
        isOpen={isArchOpen}
        onClose={() => setIsArchOpen(false)}
        activeEnv={activeEnvironment}
        metrics={metrics}
      />
    </div>
  );
}
