
const API_BASE_URL = "/api/github";

// Common API request function
async function apiRequest(url, options = {}) {
  const response = await fetch(url, {
    ...options,
    credentials: "include",
    headers: {
      "Content-Type": "application/json",
      ...options.headers,
    },
  });

  if (!response.ok) {
    let message = `Request failed: ${response.status}`;

    try {
      const errorData = await response.json();
      message =
        errorData.message ||
        errorData.error ||
        message;
    } catch {
      // Response did not contain JSON
    }

    throw new Error(message);
  }

  if (response.status === 204) {
    return null;
  }

  return response.json();
}

// 1. Check GitHub authentication
export async function getGitHubUser() {
  return apiRequest(`${API_BASE_URL}/me`);
}

// 2. Get repositories directly from GitHub
export async function getGitHubRepositories() {
  return apiRequest(`${API_BASE_URL}/my-repositories`);
}

// 3. Get repositories saved in MySQL
export async function getSavedRepositories() {
  return apiRequest(`${API_BASE_URL}/saved-repositories`);
}

// 4. Synchronize GitHub repositories with MySQL
export async function syncGitHubRepositories() {
  return apiRequest(`${API_BASE_URL}/sync-repositories`, {
    method: "POST",
  });
}

// 5. Discover dependency files in a repository
export async function discoverDependencyFiles(
  owner,
  repo,
  branch = "main"
) {
  const params = new URLSearchParams({ branch });

  return apiRequest(
    `${API_BASE_URL}/${encodeURIComponent(owner)}/${encodeURIComponent(repo)}/dependency-files?${params}`
  );
}

// 6. Parse dependencies from a repository file
export async function parseDependencies(
  owner,
  repo,
  path
) {
  const params = new URLSearchParams({ path });

  return apiRequest(
    `${API_BASE_URL}/${encodeURIComponent(owner)}/${encodeURIComponent(repo)}/parse-dependencies?${params}`
  );
}
