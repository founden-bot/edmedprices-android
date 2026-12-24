"""Where com.edmedprices.app stands on US Google Play for the words men type.

Run: python3 -I play_ranks.py            prints a table (about 20 seconds, two requests at a time)
     python3 -I play_ranks.py out.tsv    also writes it, one row per search

"-" means the app is not among the results Play shows (up to 30). Baseline: ranks-2026-12-24.tsv, read
the day the app opened and before the fuller description of the same day was live.
Read it about two and four weeks after that description is live. App opens are counted on the site:
requests to /api/v1/app whose user agent starts with EDMedPrices-Android.
"""
import concurrent.futures as cf, datetime, re, sys, urllib.parse, urllib.request

APP = "com.edmedprices.app"
SEARCHES = ["ed meds", "ed med prices", "ed pills", "ed medication", "erectile dysfunction",
            "erectile dysfunction pills", "erectile dysfunction medicine", "erectile dysfunction treatment",
            "viagra", "viagra app", "viagra price", "viagra tablets for men", "generic viagra", "cialis",
            "sildenafil", "sildenafil 100mg", "tadalafil", "tadalafil 20mg", "vardenafil", "stendra"]
UA = {"User-Agent": "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0 Safari/537.36",
      "Accept-Language": "en-US"}


def read(search):
    url = "https://play.google.com/store/search?" + urllib.parse.urlencode({"q": search, "c": "apps", "hl": "en_US", "gl": "US"})
    try:
        page = urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=25).read().decode("utf8", "replace")
    except Exception as error:
        return search, "not read (%s)" % type(error).__name__, 0
    apps = list(dict.fromkeys(re.findall(r"/store/apps/details\?id=([\w.]+)", page)))
    return search, str(apps.index(APP) + 1) if APP in apps else "-", len(apps)


with cf.ThreadPoolExecutor(2) as pool:
    rows = list(pool.map(read, SEARCHES))
day = datetime.datetime.now(datetime.timezone.utc).strftime("%Y-%m-%d %H:%M UTC")
lines = ["search\tposition\tresults\tread"] + ["%s\t%s\t%d\t%s" % (*r, day) for r in rows]
print("\n".join(lines))
if len(sys.argv) > 1:
    open(sys.argv[1], "w").write("\n".join(lines) + "\n")
