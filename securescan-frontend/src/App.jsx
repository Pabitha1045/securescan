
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

  const [monitoringLoading, setMonitoringLoading] = useState(false);
  const [activePage, setActivePage] = useState("dashboard");

  async function loadDashboardStats() {
    try {
      const response = await fetch("/api/dashboard/stats", {
        credentials: "include",
      });

      if (!response.ok) {
        throw new Error(
          `Dashboard statistics request failed (${response.status})`
        );
      }

      const data = await response.json();

      setDashboardStats({
        totalRepositories: Number(data.totalRepositories ?? 0),
        scansCompleted: Number(data.scansCompleted ?? 0),
        criticalVulnerabilities: Number(
          data.criticalVulnerabilities ?? 0
        ),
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

      setRepositories(
        Array.isArray(savedRepos) ? savedRepos : []
      );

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

  // Enable monitoring and load the initial scan created by the backend.
  async function handleEnableMonitoring() {
    if (!selectedRepository || !user?.authenticated) {
      setError("Please connect your GitHub account first.");
      return;
    }

    try {
      setMonitoringLoading(true);
      setIsScanning(true);
      setError("");
      setScanMessage("Enabling monitoring and starting security scan...");

      const fullName =
        selectedRepository.fullName ||
        selectedRepository.full_name ||
        `${user.username}/${selectedRepository.name}`;

      const [owner, repoName] = fullName.split("/");
      const githubRepoId = selectedRepository.githubRepoId;

      if (!owner || !repoName || !githubRepoId) {
        throw new Error("Invalid repository information.");
      }

      // The backend enables monitoring, performs the initial scan,
      // saves scan history, and sends the email report before responding.
      const monitoringUrl =
        `/api/github/${encodeURIComponent(owner)}/${encodeURIComponent(repoName)}` +
        `/enable-monitoring`;

      const response = await fetch(monitoringUrl, {
        method: "POST",
        credentials: "include",
        headers: {
          "Content-Type": "application/json",
        },
      });

      if (!response.ok) {
        const message = await response.text();
        throw new Error(message || "Unable to enable repository monitoring.");
      }

      const result = await response.json();

      // Update monitoring status in the selected repository and repository list.
      setSelectedRepository((previous) => ({
        ...previous,
        monitoringEnabled: true,
      }));

      setRepositories((previous) =>
        previous.map((repository) =>
          repository.githubRepoId === githubRepoId
            ? { ...repository, monitoringEnabled: true }
            : repository
        )
      );

      // Fetch the history after the backend has completed the initial scan.
      setScanMessage("Scan completed. Loading the latest scan history...");

      const historyUrl =
        `/api/github/${encodeURIComponent(owner)}/${encodeURIComponent(repoName)}` +
        `/scan-history?githubRepoId=${encodeURIComponent(githubRepoId)}`;

      const historyResponse = await fetch(historyUrl, {
        credentials: "include",
      });

      if (!historyResponse.ok) {
        throw new Error(
          "Monitoring was enabled, but scan history could not be loaded."
        );
      }

      const history = await historyResponse.json();
      const sortedHistory = Array.isArray(history)
        ? [...history].sort(
            (a, b) => new Date(b.startedAt) - new Date(a.startedAt)
          )
        : [];

      setScanHistory(sortedHistory);

      // Select the newest scan so ScanResults loads its findings.
      if (sortedHistory.length > 0) {
        setSelectedScanId(sortedHistory[0].id);
        setScanMessage(`Monitoring enabled. Latest scan #${sortedHistory[0].id} loaded.`);
      } else {
        setSelectedScanId(null);
        setScanMessage("Monitoring enabled, but no scan history was returned.");
      }

      await loadDashboardStats();

      console.log("Monitoring enabled:", result);
      console.log("Latest scan history:", sortedHistory);
    } catch (err) {
      console.error("Monitoring error:", err);
      setError(err.message || "Unable to enable monitoring.");
    } finally {
      setMonitoringLoading(false);
      setIsScanning(false);
    }
  }

  // Open repository and load its scan history.
  // Opening a repository does NOT enable monitoring.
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

      // Step 1: Load existing scan history.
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

      // Step 2: Display previous scan results if available.
      if (Array.isArray(history) && history.length > 0) {
        const sortedHistory = [...history].sort(
          (a, b) => new Date(b.startedAt) - new Date(a.startedAt)
        );

        setScanHistory(sortedHistory);
        setSelectedScanId(sortedHistory[0].id);
        setHistoryLoading(false);

        setScanMessage(
          repo.monitoringEnabled
            ? "Monitoring is enabled. Previous scan results loaded."
            : "Previous scan results loaded. Enable monitoring to scan future GitHub pushes."
        );

        return;
      }

      // Step 3: No previous scan - perform the initial scan.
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

      // Step 4: Start vulnerability scan.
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

      console.log("Initial scan result:", scanResult);

      // Step 5: Retrieve newly saved scan history.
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

      setScanHistory(
        Array.isArray(history) ? history : []
      );

      if (Array.isArray(history) && history.length > 0) {
        setScanMessage(
          "Security scan completed successfully."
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
          new Date(current.startedAt) >
          new Date(latest.startedAt)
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

        <nav className="sidebar-nav" aria-label="Main navigation">
          {[
            { id: "dashboard", label: "Dashboard", Icon: LayoutDashboard },
            { id: "github", label: "GitHub", Icon: GitBranch },
            { id: "repositories", label: "Repositories", Icon: FolderGit2 },
            { id: "vulnerabilities", label: "Vulnerabilities", Icon: ShieldAlert },
            { id: "history", label: "Scan History", Icon: History },
          ].map(({ id, label, Icon }) => (
            <button key={id} className={`nav-item ${activePage === id ? "active" : ""}`}
              onClick={() => {
                setActivePage(id);
                setSelectedRepository(null);
                setSelectedScanId(null);
                setScanHistory([]);
                setError("");
                setScanMessage("");
              }}>
              <Icon size={19} /><span>{label}</span>
            </button>
          ))}
        </nav>

        <div className="sidebar-bottom">

          <button className={`nav-item ${activePage === "settings" ? "active" : ""}`}
            onClick={() => { setActivePage("settings"); setSelectedRepository(null); setError(""); }}>
            <Settings size={19} /><span>Settings</span>
          </button>

          <div className="profile">
            <div className="avatar">
              {user?.username?.charAt(0).toUpperCase() || "?"}
            </div>

            <div>
              <strong>
                {user?.username || "Not connected"}
              </strong>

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
              Workspace / {selectedRepository?.name || ({
                dashboard: "Dashboard", github: "GitHub", repositories: "Repositories",
                vulnerabilities: "Vulnerabilities", history: "Scan History", settings: "Settings"
              }[activePage] || "Dashboard")}
            </span>

            <h1>
              {selectedRepository ? "Repository Security" : ({
                dashboard: "Security Overview", github: "GitHub Connection",
                repositories: "Your Repositories", vulnerabilities: "Vulnerability Center",
                history: "Scan History", settings: "Workspace Settings"
              }[activePage] || "Security Overview")}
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
            <a href="/oauth2/authorization/github">
              Connect GitHub
            </a>
          </div>
        )}

        {/* Dashboard */}
        {!selectedRepository ? (
          <>

            {activePage === "dashboard" && (
              <>
            <section className="welcome-section">

              <div>
                <h2>
                  Welcome back, {user?.username || "User"}
                </h2>

                <p>
                  Monitor your GitHub repositories and dependency security.
                </p>
              </div>

              <button
                className="primary-button"
                onClick={handleSync}
                disabled={
                  !user?.authenticated || syncing || loading
                }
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

                <h2>
                  {loading ? "--" : repositories.length}
                </h2>

                <p>Repositories saved in MySQL</p>
              </div>

              <div className="stat-card">
                <div className="stat-top">
                  <span>Scans Completed</span>
                  <ShieldCheck />
                </div>

                <h2>
                  {dashboardStats?.scansCompleted ?? "--"}
                </h2>

                <p>Across all repositories</p>
              </div>

              <div className="stat-card">
                <div className="stat-top">
                  <span>Critical Vulnerabilities</span>
                  <AlertTriangle />
                </div>

                <h2>
                  {dashboardStats?.criticalVulnerabilities ?? "--"}
                </h2>

                <p>Require immediate attention</p>
              </div>

              <div className="stat-card">
                <div className="stat-top">
                  <span>Vulnerability Findings</span>
                  <Bug />
                </div>

                <h2>
                  {dashboardStats?.totalVulnerabilityFindings ?? "--"}
                </h2>

                <p>Across all repositories</p>
              </div>

            </section>

            {/* Repository List */}
            <section className="panel repositories-panel">

              <div className="panel-header">

                <div>
                  <h3>Connected Repositories</h3>
                  <p>
                    Select a repository to view its security report.
                  </p>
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
                <p className="empty-activity">
                  Loading repositories...
                </p>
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
            )}

            {activePage === "repositories" && (
              <section className="panel page-panel">
                <div className="panel-header"><div><h3>All connected repositories</h3><p>Choose a repository to open its security report.</p></div>
                  <button className="text-button" onClick={handleSync} disabled={loading || syncing || !user?.authenticated}><RefreshCw size={14} className={syncing ? "spin" : ""} /> {syncing ? "Syncing..." : "Sync"}</button>
                </div>
                {loading ? <p className="empty-activity">Loading repositories...</p> : repositories.length === 0 ? <p className="empty-activity">No repositories found. Connect GitHub and sync first.</p> :
                  repositories.map((repo) => <button className="repository-row repository-clickable" key={repo.githubRepoId} onClick={() => handleRepositoryClick(repo)}>
                    <div className="repo-icon"><GitBranch size={19} /></div><div className="repo-info"><strong>{repo.fullName || repo.name}</strong><span>{repo.language || "Unknown"} · {repo.defaultBranch || "main"}</span></div>
                    <span className="connected-badge">{repo.monitoringEnabled ? "Monitoring on" : "Connected"}</span><Eye size={17} />
                  </button>)}
              </section>
            )}

            {activePage === "github" && (
              <section className="panel page-panel">
                <div className="page-intro-icon"><GitBranch size={25} /></div><h2>GitHub integration</h2>
                <p className="page-description">Connect your GitHub account to import repositories and run dependency security scans.</p>
                <div className="settings-row"><div><strong>Connection status</strong><span>{user?.authenticated ? `Connected as ${user.username}` : "GitHub is not connected"}</span></div>
                  <span className={`status-pill ${user?.authenticated ? "status-good" : "status-off"}`}>{user?.authenticated ? "Connected" : "Disconnected"}</span>
                </div>
                {user?.authenticated ? <button className="primary-button" onClick={handleSync} disabled={syncing}><RefreshCw size={15} className={syncing ? "spin" : ""} /> {syncing ? "Syncing..." : "Sync GitHub repositories"}</button> :
                  <a className="primary-button" href="/oauth2/authorization/github">Connect GitHub</a>}
              </section>
            )}

            {activePage === "vulnerabilities" && (
              <section className="panel page-panel"><div className="panel-header"><div><h3>Vulnerability reports</h3><p>Select a repository to inspect its latest scan findings.</p></div><ShieldAlert size={21} /></div>
                {repositories.length === 0 ? <p className="empty-activity">No repositories available. Connect GitHub and sync first.</p> :
                  repositories.map((repo) => <button className="repository-row repository-clickable" key={repo.githubRepoId} onClick={() => handleRepositoryClick(repo)}>
                    <div className="repo-icon"><ShieldAlert size={19} /></div><div className="repo-info"><strong>{repo.fullName || repo.name}</strong><span>Open latest scan and vulnerability findings</span></div><span className="text-button">View report <Eye size={14} /></span>
                  </button>)}
              </section>
            )}

            {activePage === "history" && (
              <section className="panel page-panel"><div className="panel-header"><div><h3>Repository scan history</h3><p>Choose a repository to load its recorded scans.</p></div><Clock size={21} /></div>
                {repositories.length === 0 ? <p className="empty-activity">No repositories available yet.</p> :
                  repositories.map((repo) => <button className="repository-row repository-clickable" key={repo.githubRepoId} onClick={() => handleRepositoryClick(repo)}>
                    <div className="repo-icon"><History size={19} /></div><div className="repo-info"><strong>{repo.fullName || repo.name}</strong><span>Open recorded scans for this repository</span></div><Eye size={17} />
                  </button>)}
              </section>
            )}

            {activePage === "settings" && (
              <section className="panel page-panel"><div className="page-intro-icon"><Settings size={25} /></div><h2>Workspace settings</h2>
                <p className="page-description">Review your current SecureScan workspace and connection details.</p>
                <div className="settings-row"><div><strong>GitHub account</strong><span>{user?.username || "Not connected"}</span></div><span className={`status-pill ${user?.authenticated ? "status-good" : "status-off"}`}>{user?.authenticated ? "Connected" : "Disconnected"}</span></div>
                <div className="settings-row"><div><strong>Repositories synced</strong><span>Repositories saved in SecureScan</span></div><strong>{repositories.length}</strong></div>
                <div className="settings-row"><div><strong>Application theme</strong><span>Dark security workspace</span></div><span className="status-pill">Default</span></div>
                <button className="primary-button" onClick={loadDashboard} disabled={loading}><RefreshCw size={15} className={loading ? "spin" : ""} /> Refresh workspace data</button>
              </section>
            )}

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
                  {selectedRepository.fullName ||
                    selectedRepository.name}
                </h2>

                <p>
                  Repository security overview and vulnerability analysis.
                </p>
              </div>

              {/* Monitoring Button */}
              <div className="repository-actions">

                <span className="repository-status">
                  {selectedRepository.isPrivate ||
                  selectedRepository.private
                    ? "Private Repository"
                    : "Public Repository"}
                </span>

                {selectedRepository.monitoringEnabled ? (

                  <span className="connected-badge">
                    <ShieldCheck size={14} />
                    Monitoring Enabled
                  </span>

                ) : (

                  <button
                    className="primary-button"
                    onClick={handleEnableMonitoring}
                    disabled={
                      monitoringLoading ||
                      !user?.authenticated
                    }
                  >
                    <ShieldCheck size={16} />

                    {monitoringLoading
                      ? "Enabling..."
                      : "Enable Monitoring"}
                  </button>

                )}

              </div>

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

                <h2>
                  {latestScan?.totalDependencies ?? "--"}
                </h2>

                <p>Latest scan</p>
              </div>

              <div className="stat-card">
                <div className="stat-top">
                  <span>Vulnerable Dependencies</span>
                  <AlertTriangle />
                </div>

                <h2>
                  {latestScan?.vulnerableDependencies ?? "--"}
                </h2>

                <p>Latest scan</p>
              </div>

              <div className="stat-card">
                <div className="stat-top">
                  <span>Vulnerability Findings</span>
                  <Bug />
                </div>

                <h2>
                  {latestScan?.totalVulnerabilities ?? "--"}
                </h2>

                <p>Latest scan</p>
              </div>

            </section>

            {/* Scan History */}
            <section className="panel activity-panel">

              <div className="panel-header">

                <div>
                  <h3>Scan History</h3>
                  <p>
                    Previous security scans for this repository.
                  </p>
                </div>

                <Clock size={20} />

              </div>

              {historyLoading ? (

                <p className="empty-activity">
                  Loading scan history...
                </p>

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
                      <span>
                        {scan.totalDependencies} dependencies
                      </span>

                      <span>
                        {scan.vulnerableDependencies} vulnerable
                      </span>

                      <span>
                        {scan.totalVulnerabilities} findings
                      </span>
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
