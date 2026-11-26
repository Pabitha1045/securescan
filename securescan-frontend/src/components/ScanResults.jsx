
import { useEffect, useState } from "react";
import {
  ShieldAlert,
  Package,
  AlertTriangle,
  CheckCircle,
  ChevronDown,
  ChevronUp,
  ExternalLink,
  RefreshCw
} from "lucide-react";
import "./ScanResults.css";

const API_URL = "/api/scans";

function ScanResults({ scanId }) {
  const [findings, setFindings] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [expanded, setExpanded] = useState(null);

  async function loadFindings() {
    try {
      setLoading(true);
      setError("");

      const response = await fetch(
        `${API_URL}/${scanId}/findings`,
        { credentials: "include" }
      );

      if (!response.ok) {
        throw new Error("Unable to fetch scan results");
      }

      const data = await response.json();
      setFindings(data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadFindings();
  }, [scanId]);

  const vulnerablePackages = new Set(
    findings.map(item => item.packageName)
  ).size;

  if (loading) {
    return <div className="scan-message">Loading scan results...</div>;
  }

  if (error) {
    return (
      <div className="scan-message error">
        {error}
        <button onClick={loadFindings}>Retry</button>
      </div>
    );
  }

  return (
    <div className="scan-container">

      <div className="scan-header">
        <div>
          <h1>Security Scan Results</h1>
          <p>Scan ID: {scanId}</p>
        </div>

        <button className="refresh-btn" onClick={loadFindings}>
          <RefreshCw size={16} /> Refresh
        </button>
      </div>

      <div className="scan-stats">
        <div className="stat-card">
          <Package />
          <div>
            <h2>{vulnerablePackages}</h2>
            <p>Vulnerable Packages</p>
          </div>
        </div>

        <div className="stat-card">
          <ShieldAlert />
          <div>
            <h2>{findings.length}</h2>
            <p>Vulnerability Findings</p>
          </div>
        </div>

        <div className="stat-card">
          <AlertTriangle />
          <div>
            <h2>{findings.filter(f => f.fixedVersion).length}</h2>
            <p>Findings With Fix Versions</p>
          </div>
        </div>
      </div>

      <div className="findings-section">
        <h2>Detected Vulnerabilities</h2>

        {findings.length === 0 ? (
          <div className="empty-state">
            <CheckCircle size={35} />
            <h3>No vulnerabilities found</h3>
          </div>
        ) : (
          findings.map(finding => (
            <div className="finding-card" key={finding.id}>

              <div className="finding-main">
                <div className="finding-info">
                  <h3>{finding.packageName}</h3>

                  <p>
                    Installed version: {finding.installedVersion}
                  </p>

                  <span className="vulnerability-id">
                    {finding.vulnerabilityId || "Unknown ID"}
                  </span>

                  <p className="finding-summary">
                    {finding.summary || "No summary available"}
                  </p>
                </div>

                <button
                  className="details-btn"
                  onClick={() =>
                    setExpanded(
                      expanded === finding.id ? null : finding.id
                    )
                  }
                >
                  Details
                  {expanded === finding.id
                    ? <ChevronUp size={16} />
                    : <ChevronDown size={16} />}
                </button>
              </div>

              {expanded === finding.id && (
                <div className="finding-details">

                  <h4>Vulnerability Description</h4>
                  <p className="details-text">
                    {finding.details || "No details available"}
                  </p>

                  <div className="fix-info">
                    <strong>Recommended fixed version:</strong>
                    <span>
                      {finding.fixedVersion || "No fix version available"}
                    </span>
                  </div>

                  <p className="cvss-info">
                    CVSS Vector: {finding.cvssVector || "Not available"}
                  </p>

                  {finding.vulnerabilityId && (
                    <a
                      href={`https://osv.dev/vulnerability/${finding.vulnerabilityId}`}
                      target="_blank"
                      rel="noreferrer"
                    >
                      View OSV advisory <ExternalLink size={14} />
                    </a>
                  )}

                </div>
              )}

            </div>
          ))
        )}
      </div>
    </div>
  );
}

export default ScanResults;
