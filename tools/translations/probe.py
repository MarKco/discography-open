"""Prints, for each host: HTTP status of the home page, the robots.txt rules that apply to `*` (and to the crawlers named on the command line), and whether
a challenge page came back. Usage: probe.py host [host ...]"""
import re
import sys
import urllib.request

UA = {'User-Agent': 'DiscographyOfflineImporter/1.0'}
for h in sys.argv[1:]:
    out = [h]
    try:
        r = urllib.request.urlopen(urllib.request.Request(f'https://{h}/', headers=UA), timeout=30)
        body = r.read(4000).lower()
        out.append(f'home {r.status}' + (' CHALLENGE' if b'cf-challenge' in body or b'just a moment' in body else ''))
    except Exception as e:
        out.append(f'home ERR {str(e)[:40]}')
    try:
        t = urllib.request.urlopen(urllib.request.Request(f'https://{h}/robots.txt', headers=UA), timeout=30).read().decode('utf-8', 'replace')
        groups, cur = {}, []
        for line in t.splitlines():
            line = line.split('#')[0].strip()
            if line.lower().startswith('user-agent:'):
                cur = [line.split(':', 1)[1].strip().lower()]
                groups.setdefault(cur[0], [])
            elif line.lower().startswith(('disallow:', 'crawl-delay:')) and cur:
                groups[cur[0]].append(line)
        star = groups.get('*', [])
        out.append('robots * : ' + ('; '.join(star)[:160] or 'nothing'))
        bad = [k for k in groups if any(b in k for b in ('anthropic', 'claude', 'gptbot', 'ccbot', 'google-extended', 'perplexity'))]
        if bad:
            out.append('AI CRAWLERS NAMED: ' + ', '.join(f'{k}={groups[k]}' for k in bad))
    except Exception as e:
        out.append(f'robots none ({str(e)[:25]})')
    print(' | '.join(out))
