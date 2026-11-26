
import { useEffect, useState } from "react";

import {
  LayoutDashboard,
  GitBranch,
  FolderGit2,
  ShieldAlert,
  History,
  Settings,
  Bell,
  Search,
  ShieldCheck,
  AlertTriangle,
  Bug,
  ArrowUpRight,
  RefreshCw,
  ChevronDown
} from "lucide-react";

import {
  getGitHubUser,
  getSavedRepositories,
  syncGitHubRepositories
} from "./services/githubService";

import "./App.css";

function App() {
  const [user, setUser] = useState(null);
  const [repositories, setRepositories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [syncing, setSyncing] = useState(false);
  const [error, setError] = useState("");

  async function loadDashboard() {
    try {
      setLoading(true);
      setError("");

      const userData = await getGitHubUser();

      if (!userData.authenticated) {
        setUser(null);
        setRepositories([]);
        return;
      }

      setUser(userData);

      const savedRepos = await getSavedRepositories();
      setRepositories(savedRepos);

    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  async function handleSync() {
    try {
      setSyncing(true);
      setError("");

      await syncGitHubRepositories();

      await loadDashboard();

    } catch (err) {
      setError(err.message);
    } finally {
      setSyncing(false);
    }
  }

  useEffect(() => {
    loadDashboard();
  }, []);

  return (
    <div className="app-container">

      <aside className="sidebar">

        <div className="brand">
          <div className="brand-icon">
            <ShieldCheck size={24} />
          </div>
          <h2>SecureScan</h2>
        </div>

        <p className="menu-label">WORKSPACE</p>

        <nav>
          <a className="nav-item active">
            <LayoutDashboard size={19} />
            Dashboard
          </a>

          <a className="nav-item">
            <GitBranch size={19} />
            GitHub
          </a>

          <a className="nav-item">
            <FolderGit2 size={19} />
            Repositories
          </a>

          <a className="nav-item">
            <ShieldAlert size={19} />
            Vulnerabilities
          </a>

          <a className="nav-item">
            <History size={19} />
            Scan History
          </a>
        </nav>

        <div className="sidebar-bottom">

          <a className="nav-item">
            <Settings size={19} />
            Settings
          </a>

          <div className="profile">
            <div className="avatar">
              {user?.username?.charAt(0).toUpperCase() || "?"}
            </div>

            <div>
              <strong>{user?.username || "Not connected"}</strong>
              <span>
                {user ? "GitHub Connected" : "GitHub Disconnected"}
              </span>
            </div>
          </div>

        </div>
      </aside>

      <main className="main-content">

        <header className="topbar">

          <div>
            <span className="breadcrumb">
              Workspace / Dashboard
            </span>

            <h1>Security Overview</h1>
          </div>

          <div className="top-actions">

            <button className="icon-button">
              <Search size={19} />
            </button>

            <button className="icon-button">
              <Bell size={19} />
            </button>

            <div className="top-profile">
              <div className="avatar">
                {user?.username?.charAt(0).toUpperCase() || "?"}
              </div>

              <span>{user?.username || "Guest"}</span>
              <ChevronDown size={15} />
            </div>

          </div>
        </header>

        <section className="welcome-section">

          <div>
            <h2>
              Welcome back, {user?.username || "User"}
            </h2>

            <p>
              Here's what's happening with your repository security.
            </p>
          </div>

          <button
            className="primary-button"
            onClick={handleSync}
            disabled={!user || syncing}
          >
            <RefreshCw size={17} />
            {syncing ? "Syncing..." : "Sync Repositories"}
          </button>

        </section>

        {error && (
          <div className="error-message">
            {error}
          </div>
        )}

        <section className="stats-grid">

          <div className="stat-card">
            <div className="stat-top">
              <span>Total Repositories</span>
              <FolderGit2 />
            </div>

            <h2>{loading ? "--" : repositories.length}</h2>

            <p>Repositories saved in MySQL</p>
          </div>

          <div className="stat-card">
            <div className="stat-top">
              <span>Scans Completed</span>
              <ShieldCheck />
            </div>

            <h2>00</h2>
            <p>Total security scans</p>
          </div>

          <div className="stat-card">
            <div className="stat-top">
              <span>Critical Vulnerabilities</span>
              <AlertTriangle />
            </div>

            <h2>00</h2>
            <p>Require immediate attention</p>
          </div>

          <div className="stat-card">
            <div className="stat-top">
              <span>Total Vulnerabilities</span>
              <Bug />
            </div>

            <h2>00</h2>
            <p>Across all repositories</p>
          </div>

        </section>

        <section className="content-grid">

          <div className="panel repositories-panel">

            <div className="panel-header">
              <div>
                <h3>Connected Repositories</h3>
                <p>Your GitHub projects</p>
              </div>

              <button
                className="text-button"
                onClick={loadDashboard}
              >
                Refresh <ArrowUpRight size={15} />
              </button>
            </div>

            {loading ? (
              <p className="empty-activity">
                Loading repositories...
              </p>
            ) : repositories.length === 0 ? (
              <p className="empty-activity">
                No repositories saved yet. Click Sync Repositories.
              </p>
            ) : (
              repositories.map((repo) => (

                <div
                  className="repository-row"
                  key={repo.githubRepoId}
                >

                  <div className="repo-icon">
                    <GitBranch size={20} />
                  </div>

                  <div className="repo-info">
                    <strong>{repo.name}</strong>

                    <span>
                      {repo.language || "Unknown"} · {repo.defaultBranch}
                    </span>
                  </div>

                  <span className="connected-badge">
                    {repo.private ? "Private" : "Public"}
                  </span>

                </div>

              ))
            )}

          </div>

          <div className="panel scan-panel">

            <div className="panel-header">
              <div>
                <h3>Security Status</h3>
                <p>Overall scan activity</p>
              </div>

              <ShieldCheck size={22} />
            </div>

            <div className="security-empty">

              <div className="security-icon">
                <ShieldCheck size={38} />
              </div>

              <h3>No scans yet</h3>

              <p>
                Start your first dependency scan to
                discover security vulnerabilities.
              </p>

            </div>

          </div>

        </section>

        <section className="panel activity-panel">

          <div className="panel-header">
            <div>
              <h3>Recent Scan Activity</h3>
              <p>Latest security scan results</p>
            </div>

            <History size={20} />
          </div>

          <div className="empty-activity">
            No scan activity available yet.
          </div>

        </section>

        <footer>
          SecureScan © 2026 · Automated Dependency Security
        </footer>

      </main>

    </div>
  );
}

export default App;
