# Security and Privacy Audit

Audit date: 2026-10-01. Scope: app manifest, command launcher boundaries, shell history, root workflows, and notification intents.

## Findings

- `RunCommandService` and the exported content provider require the app-specific dangerous `RUN_COMMAND` permission. This preserves Termux plugin compatibility, but any app explicitly granted that permission can invoke the API; changing it to signature-only would be safer but would break separately signed plugins. The document provider is guarded by Android's `MANAGE_DOCUMENTS` permission.
- Share/view aliases are intentionally exported Android entry points; their target activity is not exported. Incoming content still requires runtime validation in `FileReceiverActivity`.
- Boot and report receivers and `TermuxService` are not exported. Settings is exported but exposes no privileged command action.
- Proot/chroot install, login, backup, restore, and destructive actions are inserted into the terminal without Enter. Users must review and execute them explicitly. Root credentials are never requested or stored by Neo.
- Shell history is read locally from a bounded 128 KiB tail. Launcher ranking is local-only and can be disabled in Neon settings. No telemetry was found or added.
- OSC 7 HUD paths now accept only local `file://` URIs; malformed, remote-host, and non-file payloads are ignored.

## Follow-up risks

- The app targets SDK 28 for upstream compatibility. Before raising the target SDK, audit every `PendingIntent` and add explicit immutable/mutable flags required by modern Android.
- Broad storage and privileged optional permissions are inherited from Termux. Keep them documented and request runtime access only when a user invokes the related feature.
- Re-run intent fuzzing and clean-install tests whenever exported components or command APIs change.

Report vulnerabilities privately to the maintainers before opening a public issue. Never include tokens, private keys, transcripts, or home-directory contents in reports.
