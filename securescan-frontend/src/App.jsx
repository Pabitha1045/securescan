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
  RefreshCw,
  ChevronDown,
  ArrowLeft,
  Eye,
  Clock,
  Lock,
  Globe,
} from "lucide-react";

import {
  getGitHubUser,
  getSavedRepositories,
  syncGitHubRepositories,
} from "./services/githubService";

import ScanResults from "./components/ScanResults";
import "./App.css";

function App() {
  const [user, setUser] = useState(null);
  const [repositories, setRepositories] = useState([]);
  const [dashboardStats, setDashboardStats] = useState(null);

  const [loading, setLoading] = useState(true);
  const [syncing, setSyncing] = useState(false);

  const [error, setError] = useState("");

  const [selectedRepository, setSelectedRepository] = useState(null);
  const [scanHistory, setScanHistory] = useState([]);
  const [historyLoading, setHistoryLoading] = useState(false);

  const [selectedScanId, setSelectedScanId] = useState(null);

  const [isScanning, setIsScanning] = useState(false);
  const [scanMessage, setScanMessage] = useState("");

  async function loadDashboardStats() {
    try {
      const response = await fetch("/api/dashboard/stats", {
        credentials: "include",
      });

      if (!response.ok) {
        throw new Error(`Dashboard statistics request failed (${response.status})`);
      }

      const data = await response.json();
      setDashboardStats({
        totalRepositories: Number(data.totalRepositories ?? 0),
        scansCompleted: Number(data.scansCompleted ?? 0),
        criticalVulnerabilities: Number(data.criticalVulnerabilities ?? 0),
        totalVulnerabilityFindings: Number(
          data.totalVulnerabilityFindings ?? 0
        ),
      });
    } catch (err) {
      console.error("Dashboard statistics error:", err);
      setDashboardStats(null);
    }
  }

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
      setRepositories(Array.isArray(savedRepos) ? savedRepos : []);

      await loadDashboardStats();
    } catch (err) {
      console.error("Dashboard loading error:", err);
      setError(err.message || "Unable to load dashboard.");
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
      console.error("Repository sync error:", err);
      setError(err.message || "Repository synchronization failed.");
    } finally {
      setSyncing(false);
    }
  }

  // Enable monitoring whenever the user selects a repository.
  // Then load its scan history or perform its first scan.
  async function handleRepositoryClick(repo) {
    try {
      setSelectedRepository(repo);
      setScanHistory([]);
      setSelectedScanId(null);

      setHistoryLoading(true);
      setIsScanning(false);

      setError("");
      setScanMessage("");

      const fullName =
        repo.fullName ||
        repo.full_name ||
        `${user?.username}/${repo.name}`;

      const [owner, repoName] = fullName.split("/");
      const githubRepoId = repo.githubRepoId;
      const branch = repo.defaultBranch || "main";

      if (!owner || !repoName || !githubRepoId) {
        throw new Error("Repository information is incomplete.");
      }

      // Step 1: Enable daily monitoring for this repository.
      const monitoringUrl =
        `/api/github/${encodeURIComponent(owner)}/${encodeURIComponent(repoName)}` +
        `/enable-monitoring`;

      const monitoringResponse = await fetch(monitoringUrl, {
        method: "POST",
        credentials: "include",
        headers: {
          "Content-Type": "application/json",
        },
      });

      if (!monitoringResponse.ok) {
        const message = await monitoringResponse.text();
        throw new Error(
          message || "Unable to enable daily repository monitoring."
        );
      }

      const monitoringResult = await monitoringResponse.json();
      console.log("Repository monitoring enabled:", monitoringResult);

      // Step 2: Check existing scan history.
      const historyUrl =
        `/api/github/${encodeURIComponent(owner)}/${encodeURIComponent(repoName)}` +
        `/scan-history?githubRepoId=${encodeURIComponent(githubRepoId)}`;

      const historyResponse = await fetch(historyUrl, {
        credentials: "include",
      });

      if (!historyResponse.ok) {
        throw new Error("Unable to load repository scan history.");
      }

      let history = await historyResponse.json();

      // Step 3: If scan history exists, display previous results.
      if (Array.isArray(history) && history.length > 0) {
        setScanHistory(history);
        setHistoryLoading(false);
        setScanMessage(
          "Daily monitoring is enabled. Previous scan results loaded successfully."
        );
        return;
      }

      // Step 4: No previous scan - start automatic scanning.
      setHistoryLoading(false);
      setIsScanning(true);
      setScanMessage("Discovering dependency files...");

      const discoveryUrl =
        `/api/github/${encodeURIComponent(owner)}/${encodeURIComponent(repoName)}` +
        `/dependency-files?branch=${encodeURIComponent(branch)}`;

      const discoveryResponse = await fetch(discoveryUrl, {
        credentials: "include",
      });

      if (!discoveryResponse.ok) {
        throw new Error("Unable to discover dependency files.");
      }

      const files = await discoveryResponse.json();

      // Current automatic implementation supports NPM lockfiles.
      const lockFile = files.find(
        (file) =>
          file.ecosystem === "NPM" &&
          file.fileName === "package-lock.json"
      );

      if (!lockFile) {
        throw new Error(
          "No supported NPM package-lock.json was found. " +
            "Automatic scanning for this repository type is not available yet."
        );
      }

      // Step 5: Start the vulnerability scan.
      setScanMessage(
        `Scanning ${lockFile.filePath}. Checking dependencies against OSV...`
      );

      const scanUrl =
        `/api/github/${encodeURIComponent(owner)}/${encodeURIComponent(repoName)}` +
        `/scan-npm?path=${encodeURIComponent(lockFile.filePath)}` +
        `&githubRepoId=${encodeURIComponent(githubRepoId)}`;

      const scanResponse = await fetch(scanUrl, {
        method: "GET",
        credentials: "include",
      });

      const scanResult = await scanResponse.text();

      if (!scanResponse.ok) {
        throw new Error(scanResult || "Dependency scan failed.");
      }

      console.log("Automatic scan result:", scanResult);

      // Step 6: Retrieve the newly saved scan history.
      setScanMessage("Scan completed. Loading vulnerability results...");

      const updatedHistoryResponse = await fetch(historyUrl, {
        credentials: "include",
      });

      if (!updatedHistoryResponse.ok) {
        throw new Error(
          "Scan completed, but scan history could not be loaded."
        );
      }

      history = await updatedHistoryResponse.json();
      setScanHistory(Array.isArray(history) ? history : []);

      if (Array.isArray(history) && history.length > 0) {
        setScanMessage(
          "Security scan completed successfully. Daily monitoring is enabled."
        );
      } else {
        setScanMessage(
          "Scan finished, but no scan history was returned."
        );
      }
    } catch (err) {
      console.error("Repository scan error:", err);
      setError(err.message || "Unable to scan repository.");
    } finally {
      setHistoryLoading(false);
      setIsScanning(false);
    }
  }

  useEffect(() => {
    loadDashboard();
  }, []);

  const latestScan =
    scanHistory.length > 0
      ? scanHistory.reduce((latest, current) =>
          new Date(current.startedAt) > new Date(latest.startedAt)
            ? current
            : latest
        )
      : null;

  const totalScans = scanHistory.length;

  return (
    <div className="app-container">
      {/* Sidebar */}
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-icon">
            <ShieldCheck size={23} />
          </div>
          <h2>SecureScan</h2>
        </div>

        <p className="menu-label">WORKSPACE</p>

        <nav>
          <button
            className={`nav-item ${!selectedRepository ? "active" : ""}`}
            onClick={() => {
              setSelectedRepository(null);
              setSelectedScanId(null);
              setScanHistory([]);
              setError("");
              setScanMessage("");
            }}
          >
            <LayoutDashboard size={19} />
            Dashboard
          </button>

          <button className="nav-item">
            <GitBranch size={19} />
            GitHub
          </button>

          <button className="nav-item">
            <FolderGit2 size={19} />
            Repositories
          </button>

          <button className="nav-item">
            <ShieldAlert size={19} />
            Vulnerabilities
          </button>

          <button className="nav-item">
            <History size={19} />
            Scan History
          </button>
        </nav>

        <div className="sidebar-bottom">
          <button className="nav-item">
            <Settings size={19} />
            Settings
          </button>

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

      {/* Main Content */}
      <main className="main-content">
        {/* Topbar */}
        <header className="topbar">
          <div>
            <span className="breadcrumb">
              Workspace / {selectedRepository?.name || "Dashboard"}
            </span>
            <h1>
              {selectedRepository
                ? "Repository Security"
                : "Security Overview"}
            </h1>
          </div>

          <div className="top-actions">
            <button className="icon-button">
              <Search size={18} />
            </button>

            <button className="icon-button">
              <Bell size={18} />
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

        {/* Error Message */}
        {error && (
          <div className="error-message">
            <AlertTriangle size={17} />
            <span>{error}</span>
          </div>
        )}

        {/* GitHub Authentication */}
        {!loading && !user?.authenticated && (
          <div className="error-message">
            GitHub is not connected.
            <a href="/oauth2/authorization/github">Connect GitHub</a>
          </div>
        )}

        {/* Dashboard */}
        {!selectedRepository ? (
          <>
            <section className="welcome-section">
              <div>
                <h2>Welcome back, {user?.username || "User"}</h2>
                <p>
                  Monitor your GitHub repositories and dependency security.
                </p>
              </div>

              <button
                className="primary-button"
                onClick={handleSync}
                disabled={!user?.authenticated || syncing || loading}
              >
                <RefreshCw
                  size={16}
                  className={syncing ? "spin" : ""}
                />
                {syncing ? "Syncing..." : "Sync Repositories"}
              </button>
            </section>

            {/* Dashboard Statistics */}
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
                <h2>{dashboardStats?.scansCompleted ?? "--"}</h2>
                <p>Across all repositories</p>
              </div>

              <div className="stat-card">
                <div className="stat-top">
                  <span>Critical Vulnerabilities</span>
                  <AlertTriangle />
                </div>
                <h2>{dashboardStats?.criticalVulnerabilities ?? "--"}</h2>
                <p>Require immediate attention</p>
              </div>

              <div className="stat-card">
                <div className="stat-top">
                  <span>Vulnerability Findings</span>
                  <Bug />
                </div>
                <h2>{dashboardStats?.totalVulnerabilityFindings ?? "--"}</h2>
                <p>Across all repositories</p>
              </div>
            </section>

            {/* Repository List */}
            <section className="panel repositories-panel">
              <div className="panel-header">
                <div>
                  <h3>Connected Repositories</h3>
                  <p>Select a repository to view its security report.</p>
                </div>

                <button
                  className="text-button"
                  onClick={loadDashboard}
                  disabled={loading}
                >
                  <RefreshCw size={14} />
                  Refresh
                </button>
              </div>

              {loading ? (
                <p className="empty-activity">Loading repositories...</p>
              ) : repositories.length === 0 ? (
                <p className="empty-activity">
                  No repositories found. Click Sync Repositories.
                </p>
              ) : (
                repositories.map((repo) => (
                  <button
                    className="repository-row repository-clickable"
                    key={repo.githubRepoId}
                    onClick={() => handleRepositoryClick(repo)}
                  >
                    <div className="repo-icon">
                      <GitBranch size={19} />
                    </div>

                    <div className="repo-info">
                      <strong>{repo.name}</strong>
                      <span>
                        {repo.language || "Unknown"} ·{" "}
                        {repo.defaultBranch || "main"}
                      </span>
                    </div>

                    <span className="connected-badge">
                      {repo.isPrivate || repo.private ? (
                        <>
                          <Lock size={11} />
                          Private
                        </>
                      ) : (
                        <>
                          <Globe size={11} />
                          Public
                        </>
                      )}
                    </span>

                    <Eye size={17} />
                  </button>
                ))
              )}
            </section>
          </>
        ) : (
          /* Selected Repository Page */
          <section className="repository-details">
            <button
              className="text-button back-button"
              onClick={() => {
                setSelectedRepository(null);
                setSelectedScanId(null);
                setScanHistory([]);
                setError("");
                setScanMessage("");
              }}
            >
              <ArrowLeft size={16} />
              Back to repositories
            </button>

            <section className="welcome-section">
              <div>
                <h2>
                  {selectedRepository.fullName || selectedRepository.name}
                </h2>
                <p>
                  Repository security overview and vulnerability analysis.
                </p>
              </div>

              <span className="repository-status">
                {selectedRepository.isPrivate ||
                selectedRepository.private
                  ? "Private Repository"
                  : "Public Repository"}
              </span>
            </section>

            {/* Scanning Progress */}
            {isScanning && (
              <div className="scanning-panel">
                <div className="scanning-animation">
                  <RefreshCw size={28} />
                </div>

                <h3>Security Scan in Progress</h3>
                <p>{scanMessage}</p>

                <div className="scanning-progress">
                  <div className="scanning-progress-bar" />
                </div>

                <span>
                  SecureScan is checking your dependencies against OSV.
                  Please keep this page open.
                </span>
              </div>
            )}

            {/* Scan Status */}
            {scanMessage && !isScanning && (
              <div className="scan-success-message">
                <ShieldCheck size={18} />
                {scanMessage}
              </div>
            )}

            {/* Repository Statistics */}
            <section className="stats-grid">
              <div className="stat-card">
                <div className="stat-top">
                  <span>Total Scans</span>
                  <History />
                </div>
                <h2>{totalScans}</h2>
                <p>Recorded scans</p>
              </div>

              <div className="stat-card">
                <div className="stat-top">
                  <span>Total Dependencies</span>
                  <FolderGit2 />
                </div>
                <h2>{latestScan?.totalDependencies ?? "--"}</h2>
                <p>Latest scan</p>
              </div>

              <div className="stat-card">
                <div className="stat-top">
                  <span>Vulnerable Dependencies</span>
                  <AlertTriangle />
                </div>
                <h2>{latestScan?.vulnerableDependencies ?? "--"}</h2>
                <p>Latest scan</p>
              </div>

              <div className="stat-card">
                <div className="stat-top">
                  <span>Vulnerability Findings</span>
                  <Bug />
                </div>
                <h2>{latestScan?.totalVulnerabilities ?? "--"}</h2>
                <p>Latest scan</p>
              </div>
            </section>

            {/* Scan History */}
            <section className="panel activity-panel">
              <div className="panel-header">
                <div>
                  <h3>Scan History</h3>
                  <p>Previous security scans for this repository.</p>
                </div>
                <Clock size={20} />
              </div>

              {historyLoading ? (
                <p className="empty-activity">Loading scan history...</p>
              ) : scanHistory.length === 0 && !isScanning ? (
                <p className="empty-activity">
                  {error
                    ? "Unable to load scan history."
                    : "No scan history available yet."}
                </p>
              ) : (
                scanHistory.map((scan) => (
                  <div className="scan-history-row" key={scan.id}>
                    <div>
                      <strong>Scan #{scan.id}</strong>
                      <p>
                        {scan.scanType} · {scan.status}
                      </p>
                      <p>
                        {new Date(scan.startedAt).toLocaleString()}
                      </p>
                    </div>

                    <div className="scan-history-counts">
                      <span>{scan.totalDependencies} dependencies</span>
                      <span>
                        {scan.vulnerableDependencies} vulnerable
                      </span>
                      <span>{scan.totalVulnerabilities} findings</span>
                    </div>

                    <button
                      className="primary-button"
                      onClick={() => setSelectedScanId(scan.id)}
                    >
                      <Eye size={15} />
                      View Findings
                    </button>
                  </div>
                ))
              )}
            </section>

            {/* Individual Vulnerability Findings */}
            {selectedScanId !== null && (
              <section className="panel activity-panel">
                <button
                  className="text-button back-button"
                  onClick={() => setSelectedScanId(null)}
                >
                  <ArrowLeft size={16} />
                  Back to scan history
                </button>

                <ScanResults scanId={selectedScanId} />
              </section>
            )}
          </section>
        )}

        <footer>
          SecureScan © 2026 · Automated Dependency Security
        </footer>
      </main>
    </div>
  );
}

export default App;
