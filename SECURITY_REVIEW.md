# Preliminary source security review

This is a static inspection of the prepared local archive, not a complete security audit. No code was executed and the archive has not been built.

## Findings observed

- The source contains a remote texture loader (RemoteTextureCache) that opens URLs supplied to it and decodes images. Treat remote image URLs as untrusted; consider host allowlisting, timeouts, response-size limits, and disabling remote textures by default.
- The translator module contains HTTP networking. Review the provider endpoint, request payload, and whether chat text or other player-entered content is sent off-device. Make this behavior explicit and opt-in.
- Proxy-checking services perform network activity. Review destination hosts and whether proxy credentials are transmitted to third parties.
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
