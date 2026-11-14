import { useState, useEffect, useCallback } from 'react';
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

  const fetchStatusAndEnvironments = useCallback(async () => {
    try {
      const status = await api.getSystemStatus().catch(() => ({ status: 'DOWN' }));
      setSystemStatus(status);

      const envs = await api.listEnvironments().catch(() => []);
      setEnvironments(envs);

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
      console.error('Failed to load initial data:', err);
    }
  }, []);

  const fetchMetricsAndEvents = useCallback(async (envId) => {
    if (!envId) return;
    try {
      const [m, ev] = await Promise.all([
        api.getMetrics(envId).catch(() => null),
        api.getEvents(envId, 50).catch(() => []),
      ]);
      if (m) setMetrics(m);
      if (ev) setEvents(ev);
    } catch (err) {
      console.error('Failed to fetch metrics:', err);
    }
  }, []);

  useEffect(() => {
    let ignore = false;
    async function load() {
      try {
        const status = await api.getSystemStatus().catch(() => ({ status: 'DOWN' }));
        if (!ignore) setSystemStatus(status);

        const envs = await api.listEnvironments().catch(() => []);
        if (!ignore) {
          setEnvironments(envs);
          if (envs.length > 0) {
            setSelectedEnvId((cur) => cur || envs[0].id);
          }
        }
      } catch (err) {
        console.error(err);
      }
    }
    load();
    return () => {
      ignore = true;
    };
  }, []);

  useEffect(() => {
    if (!selectedEnvId) return;
    let ignore = false;
    async function loadData() {
      try {
        const [m, ev] = await Promise.all([
          api.getMetrics(selectedEnvId).catch(() => null),
          api.getEvents(selectedEnvId, 50).catch(() => []),
        ]);
        if (!ignore) {
          if (m) setMetrics(m);
          if (ev) setEvents(ev);
        }
      } catch (err) {
        console.error(err);
      }
    }
    loadData();
    return () => {
      ignore = true;
    };
  }, [selectedEnvId]);

  const handleCreateEnvironment = async (name) => {
    setLoading(true);
    try {
      const newEnv = await api.createEnvironment(name);
      await fetchStatusAndEnvironments();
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
      await fetchStatusAndEnvironments();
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
    await fetchStatusAndEnvironments();
    await fetchMetricsAndEvents(id);
    return res;
  };

  const handleApplyMigration = async (id, sql) => {
    const res = await api.applyMigration(id, sql);
    await fetchStatusAndEnvironments();
    await fetchMetricsAndEvents(id);
    return res;
  };

  const handleSimulateTraffic = async (id, count) => {
    const res = await api.simulateTraffic(id, count);
    if (res.metrics) setMetrics(res.metrics);
    if (res.recentEvents) {
      setEvents((prev) => [...res.recentEvents, ...prev].slice(0, 50));
    }
    await fetchMetricsAndEvents(id);
    return res;
  };

  const handleResetMetrics = async (id) => {
    await api.resetMetrics(id);
    await fetchMetricsAndEvents(id);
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
        onRefresh={fetchStatusAndEnvironments}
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
