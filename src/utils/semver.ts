export function stripVersionPrefix(tag: string): string {
  return tag.trim().replace(/^[vV]/, '');
}

export function isNewerVersion(remoteTag: string, localVersion: string): boolean {
  const remote = stripVersionPrefix(remoteTag);
  const local = stripVersionPrefix(localVersion);

  const rParts = remote.split('.').map((p) => {
    const match = p.match(/^\d+/);
    return match ? parseInt(match[0], 10) : 0;
  });
  const lParts = local.split('.').map((p) => {
    const match = p.match(/^\d+/);
    return match ? parseInt(match[0], 10) : 0;
  });

  const maxLen = Math.max(rParts.length, lParts.length);
  for (let i = 0; i < maxLen; i += 1) {
    const r = rParts[i] ?? 0;
    const l = lParts[i] ?? 0;
    if (r !== l) return r > l;
  }
  return false;
}

export function buildGitHubReleaseHeaders(updateToken: string): Record<string, string> {
  const headers: Record<string, string> = {
    Accept: 'application/vnd.github+json',
    'User-Agent': 'ArcadeHub-Android',
  };
  const trimmed = updateToken.trim();
  if (trimmed.length > 0) {
    headers.Authorization = `Bearer ${trimmed}`;
  }
  return headers;
}
