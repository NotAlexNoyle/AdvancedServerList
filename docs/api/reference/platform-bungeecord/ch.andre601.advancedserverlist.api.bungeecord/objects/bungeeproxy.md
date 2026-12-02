---
api: true

methods:
  - name: 'getServers'
    description: 'Returns a <code>Map&lt;String, ServerInfo&gt;</code> where the key is the name of the server and the value the ServerInfo of the proxy.'
    returns: 'Possibly-empty Map containing pairs of Strings and ServerInfos.'
    type:
      name: 'Map<String, ServerInfo>'
      type: 'object'

inherits:
  'ch.andre601.advancedserverlist.api.objects.GenericServer':
    link: '../../../api/ch.andre601.advancedserverlist.api/objects/genericserver.md'
    list:
      - name: 'getPlayersOnline()'
        link: 'getplayersonline'
      - name: 'getPlayersMax()'
        link: 'getplayersmax'
      - name: 'getHost()'
        link: 'gethost'
---

# <api__interface></api__interface> BungeeProxy

/// warning | Module removed
The BungeeCord Module was removed in v5.  
This reference remains for documentation purposes, but any support for it is **not** provided!
///