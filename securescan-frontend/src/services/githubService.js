
const API_BASE_URL = "/api/github";

export async function getGitHubUser() {
  const response = await fetch(`${API_BASE_URL}/me`);

  if (!response.ok) {
    throw new Error("Unable to fetch GitHub user");
  }

  return response.json();
}

export async function getGitHubRepositories() {
  const response = await fetch(
    `${API_BASE_URL}/my-repositories`
  );

  if (!response.ok) {
    throw new Error("Unable to fetch GitHub repositories");
  }

  return response.json();
}

export async function syncGitHubRepositories() {
  const response = await fetch(
    `${API_BASE_URL}/sync-repositories`,
    {
      method: "POST"
    }
  );

  if (!response.ok) {
    throw new Error("Repository synchronization failed");
  }

  return response.json();
}

export async function getSavedRepositories() {
  const response = await fetch(
    `${API_BASE_URL}/saved-repositories`
  );

  if (!response.ok) {
    throw new Error("Unable to fetch saved repositories");
  }

  return response.json();
}
