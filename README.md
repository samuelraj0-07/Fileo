# DriveFolio

An Android Gallery & File Manager (Kotlin, Jetpack Compose, Material 3) for managing **multiple Google Drive folder links from different Drives** (My Drive, Shared With Me, and Shared Drives / Team Drives) with both read and full write/edit support.

## Features

- **Multi-Drive Organization:** Tag each linked folder with its source Drive label (e.g., *Personal Drive*, *Studio Shared Drive*, *Client Drive*) and filter folders by Drive. Every Drive API call passes `supportsAllDrives=true` and `includeItemsFromAllDrives=true`.
- **Full Read / Write / Edit Controls:**
  - Create new subfolders inside any writable folder.
  - Upload photos/videos (Android Photo Picker) and arbitrary files (Storage Access Framework) with zero broad storage permissions.
  - Rename files and subfolders directly in the app.
  - Move items to Google Drive Trash or delete permanently (with confirmation).
  - Full edit/rename/create/upload works immediately inside **Preview Mode** sample folders, and against live Google Drives when an **OAuth 2.0 Bearer access token** is provided.
- **Per-Folder Access Tokens for Different Drives:** Configure a default OAuth 2.0 Bearer token in **Settings**, or attach a separate token directly to any linked folder when managing folders owned by different Google accounts/drives.
- **Unified Gallery & Files:** 3-column media grid with full-screen pinch-to-zoom viewer + searchable/sortable unified file list with MIME filter chips and metadata sheet.

## Important: API Key vs. OAuth 2.0 Token

Google Drive API v3 enforces the following rule even on *"Anyone with the link can edit"* folders:

- **API Key (`DRIVE_API_KEY`):** Read-only access to **publicly shared** folders. Google blocks `POST`, `PATCH`, and `DELETE` requests with HTTP `401` if no OAuth token is sent.
- **OAuth 2.0 Bearer Access Token (`ya29.…`):** Required for **full read/write/edit** (upload, create folder, rename, trash/delete) and for reading non-public Shared Drives.

### Getting a Token or Key
- **Read-Only Public API Key:** In [Google Cloud Console](https://console.cloud.google.com/), enable **Google Drive API**, then go to **Credentials → Create Credentials → API key**.
- **Read/Write OAuth Token (scope `https://www.googleapis.com/auth/drive`):** Generate via your Google Cloud OAuth 2.0 client or OAuth 2.0 Playground, then paste into **Settings → OAuth 2.0 Access Token** (or inside each folder's **Edit / Access Token** dialog for separate drives).

## Building via GitHub Actions

Push to `main` or run **workflow_dispatch** from `.github/workflows/build.yml` to compile and upload `app-debug.apk`.
Optional repository secret: `DRIVE_API_KEY` (injected into `.env` at build time).

> **Security Warning:** Never commit `.env` or share APKs containing live API keys or OAuth tokens publicly.
