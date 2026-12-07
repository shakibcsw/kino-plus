#!/usr/bin/env node

/**
 * ensure-electron.mjs
 *
 * Verifies that the Electron binary in node_modules/electron was extracted
 * completely (working around Node.js v26+ premature exit in extract-zip)
 * and repairs it from @electron/get cache if dist/ or path.txt is missing.
 */

import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { fileURLToPath } from 'node:url';

if (process.env.ELECTRON_SKIP_BINARY_DOWNLOAD) {
  process.exit(0);
}

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const rootDir = path.resolve(__dirname, '..');
const electronDir = path.join(rootDir, 'node_modules', 'electron');
const electronPkgPath = path.join(electronDir, 'package.json');

if (!fs.existsSync(electronPkgPath)) {
  process.exit(0);
}

function getPlatformPath(platform) {
  switch (platform) {
    case 'mas':
    case 'darwin':
      return 'Electron.app/Contents/MacOS/Electron';
    case 'freebsd':
    case 'openbsd':
    case 'linux':
      return 'electron';
    case 'win32':
      return 'electron.exe';
    default:
      throw new Error(`Unsupported Electron platform: ${platform}`);
  }
}

const platform = process.env.npm_config_platform || os.platform();
const arch = process.env.npm_config_arch || os.arch();
const platformPath = getPlatformPath(platform);
const distDir = process.env.ELECTRON_OVERRIDE_DIST_PATH || path.join(electronDir, 'dist');
const pathTxtFile = path.join(electronDir, 'path.txt');
const { version } = JSON.parse(fs.readFileSync(electronPkgPath, 'utf8'));

function isInstalled() {
  try {
    const installedVersion = fs
      .readFileSync(path.join(distDir, 'version'), 'utf8')
      .replace(/^v/, '')
      .trim();
    if (installedVersion !== version) return false;
    if (fs.readFileSync(pathTxtFile, 'utf8') !== platformPath) return false;
    return fs.existsSync(path.join(distDir, platformPath));
  } catch {
    return false;
  }
}

if (isInstalled()) {
  console.log(`[ensure-electron] Electron v${version} binary verified.`);
  process.exit(0);
}

console.log(`[ensure-electron] Repairing Electron v${version} (${platform}-${arch})...`);

const requireFromElectron = createRequire(electronPkgPath);
const { downloadArtifact } = requireFromElectron('@electron/get');
const checksums = JSON.parse(
  fs.readFileSync(path.join(electronDir, 'checksums.json'), 'utf8')
);

const zipPath = await downloadArtifact({
  version,
  artifactName: 'electron',
  force: process.env.force_no_cache === 'true',
  cacheRoot: process.env.electron_config_cache,
  checksums:
    process.env.electron_use_remote_checksums ?? process.env.npm_config_electron_use_remote_checksums
      ? undefined
      : checksums,
  platform,
  arch,
});

fs.rmSync(distDir, { recursive: true, force: true });
fs.mkdirSync(distDir, { recursive: true });

try {
  execFileSync('tar', ['-xf', zipPath, '-C', distDir], { stdio: 'inherit' });
} catch (tarErr) {
  if (platform === 'win32') {
    execFileSync(
      'powershell',
      [
        '-NoProfile',
        '-Command',
        `Expand-Archive -LiteralPath '${zipPath.replace(/'/g, "''")}' -DestinationPath '${distDir.replace(/'/g, "''")}' -Force`,
      ],
      { stdio: 'inherit' }
    );
  } else {
    throw tarErr;
  }
}

const extractedTypes = path.join(distDir, 'electron.d.ts');
const targetTypes = path.join(electronDir, 'electron.d.ts');
if (fs.existsSync(extractedTypes)) {
  fs.renameSync(extractedTypes, targetTypes);
}

fs.writeFileSync(pathTxtFile, platformPath, 'utf8');

if (!isInstalled()) {
  throw new Error('[ensure-electron] Failed to verify Electron binary after extraction.');
}

console.log(`[ensure-electron] Electron v${version} installed successfully.`);
