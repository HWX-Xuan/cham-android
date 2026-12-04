# IP geo providers

Checked from the development machine on 2026-12-04 with a plain HTTPS GET and a
`Cham/0.1` user agent. The device may see different results (carrier NAT, VPN,
region blocks), so the app treats every provider as best-effort.

| Provider | Endpoint | Result | Notes |
| --- | --- | --- | --- |
| ipwho.is | `https://ipwho.is/` | 200, `country_code`, `timezone.id` | used |
| geojs.io | `https://get.geojs.io/v1/ip/geo.json` | 200, `country_code`, `timezone` | used |
| freeipapi.com | `https://freeipapi.com/api/json` | 200, `countryCode`, `timeZone` | used |
| country.is | `https://api.country.is/` | 200, `country` | used, country only |
| ipapi.co | `https://ipapi.co/json/` | 403 (Cloudflare challenge on this network) | kept, fails gracefully |
| ipinfo.io | `https://ipinfo.io/json` | read timeout from this network | kept, fails gracefully |

That gives four providers that answer reliably and two optional extras; the
resolver still needs at least one usable answer and reports `FAILED` otherwise.

Manual lookup uses the same providers with the address in the path or query:
`https://ipwho.is/<ip>`, `https://ipapi.co/<ip>/json/`,
`https://ipinfo.io/<ip>/json`, `https://get.geojs.io/v1/ip/geo/<ip>.json`,
`https://freeipapi.com/api/json/<ip>`, `https://api.country.is/<ip>`.

The `fixtures/` directory in `app/src/test/resources` holds the successful shapes
used by the parser tests, so a schema change in a provider shows up as a failing
test instead of a silent regression on the phone.
