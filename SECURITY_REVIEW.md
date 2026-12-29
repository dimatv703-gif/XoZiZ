# Preliminary source security review

This is a static inspection of the prepared local archive, not a complete security audit. No code was executed and the archive has not been built.

## Findings observed

- The source contains a remote texture loader (RemoteTextureCache) that opens URLs supplied to it and decodes images. Treat remote image URLs as untrusted; consider host allowlisting, timeouts, response-size limits, and disabling remote textures by default.
- The translator module intercepts incoming chat and outgoing player chat, then requests Google Translate's mobile web endpoint. Outgoing chat text is URL-encoded into the request URL and sent to Google; incoming server chat text is also sent for translation. This is a privacy-relevant data transfer and should be clearly disclosed, disabled by default, and opt-in. Check whether this interception changes message delivery semantics.
- Proxy-checking services connect through configured proxies to the fixed host crystalpvp.cc on port 25565. SOCKS authentication credentials are supplied to the configured proxy as part of proxy authentication. Do not enter credentials for untrusted proxy providers; consider a user-visible destination setting and clear consent.
- Discord Rich Presence uses local Discord IPC. This is distinct from uploading game credentials, but it still communicates local game/process activity to the Discord client.
- The legacy online-user/promotion service has been partly neutralized in the prepared archive: its list-fetch methods return empty results and the promotion callback is inert. The class still contains obsolete HTTP imports and helper code; remove dead networking remnants during a rights-cleared source cleanup.
- A static scan found no direct use of Runtime.exec or ProcessBuilder in Java source files. This does not establish that bundled libraries are safe.

## Before calling the client trusted

1. Review the bundled libs/zizaclient-bundled-libs.jar separately; it was not decompiled or audited here.
2. Inspect every network-capable feature and document exact destinations and transmitted data.
3. Add connection/read timeouts, strict response-size limits, and explicit user consent for features that transmit user data.
4. Test offline startup and confirm no unexpected outbound requests.
5. Obtain redistribution permission for all upstream code and bundled assets before importing the archive into this public repository.

Do not use this preliminary review as a claim that the client is malware-free or safe to install.
