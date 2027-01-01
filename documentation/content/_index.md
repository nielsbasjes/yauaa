+++
title = "Yauaa: Yet Another UserAgent Analyzer"
linkTitle = "Yauaa"
description = "This is a java library that tries to parse and analyze the useragent string (and when available the User-Agent Client Hints) and extract as many relevant attributes as possible."
+++
This is a java library that tries to parse and analyze the useragent string (and when available the User-Agent Client Hints) and extract as many relevant attributes as possible.

Works with Java, Scala, Kotlin and provides ready for use UDFs for several processing systems.

The full documentation can be found here [https://yauaa.basjes.nl](https://yauaa.basjes.nl)

If you just want to give it a quick try then you can do that with your own browser here: [https://try.yauaa.basjes.nl/](https://try.yauaa.basjes.nl/) (runs on a very slow and rate limited machine).

---

## HIGH Profile release notes:

These are only the highlights for the last few releases, the full changelog can be found [here](https://github.com/nielsbasjes/yauaa/blob/main/CHANGELOG.md).

### NEXT RELEASE
- New/improved detections:
  - LayoutEngineName cleanup when fully lowercase.
  - Signature-Agent, more tests, better resilience.

### Version v8.4.0
- New/improved detections:
  - Debian/Ubuntu APT
  - Apps with `Scan` are not always robots (by [Ana DuCristea](https://github.com/AnaCoda)).
  - Recognize Claude-User and Perplexity-User retrieval agents (by [Ana DuCristea](https://github.com/AnaCoda)).
  - New AgentClass `AI Agent` for AI assistants that fetch a page because a person asked (ChatGPT-User, Claude-User, Perplexity-User). These were `Robot`; all other fields stay the same (by [Ana DuCristea](https://github.com/AnaCoda)).
  - Cypress is a Testclient; AWS Kendra, Q Business, Quick and Bedrock crawlers and Lightpanda are robots (by [Ana DuCristea](https://github.com/AnaCoda)).
  - `HeadlessChrome` in the Client Hints (with a normal Chrome User-Agent) is now a `Robot` (by [Ana DuCristea](https://github.com/AnaCoda)).
  - MistralAI-User and Meta-ExternalFetcher are now AgentClass `AI Agent` (by [Ana DuCristea](https://github.com/AnaCoda)).
  - Classify a list of Robots and Crawlers, improve Nutch detection (by [Adi Buchmann](https://github.com/abuchmann-ga)).
  - Apple TV 4K (4th generation) (by [Mauro Piccotti](https://github.com/nonno)).
  - Recognize Google’s Gemini Notebook fetcher (by [Rogier Slag](https://github.com/rogierslag)).
  - Recognize the FreshRSS feed fetcher (by [Rogier Slag](https://github.com/rogierslag)).
  - [Ladybird](https://ladybird.org) is a new browser with a new LayoutEngine.
  - The Google "user triggered fetchers" are classified as Robots.
  - Some more Google Common and Special case crawlers.
  - Recognize known Signature-Agent claims (by [Ana DuCristea](https://github.com/AnaCoda)).
  - Avoid building mutable fields on User-Agent cache hits (by [Ana DuCristea](https://github.com/AnaCoda)).
  - Ignore the psi-exam-extension (browser plugin)
  - Recognize Tibber, Playwright

### Version v8.3.0
- Analyzer:
  - Migrate from JSR305 to JSpecify annotations
- Webapp:
  - Added basic MCP Tool
- New/improved detections:
  - Better Oppo and OnePlus brand detection

### Version v8.2.0
- New/improved detections:
  - Robots: Meta/Facebook robots, KakaoTalk Scrap

### Version v8.1.1
- New/improved detections:
    - Fixed a few rules that had conflicts.

### Version v8.1.0
- UDFs:
    - Nifi UDF works on Nifi 1.28.1 and Nifi 2.8.0
- New/improved detections:
    - Robots: OpenAI, Palo Alto Networks, Gitlab Kubernetes Agent Service
    - Apps: KakaoTalk, Bitwarden
    - Hisense HiBrowser, Sraf Browser and Hisense Vidaa platform running on TVs of several brands.

### Version v8.0.0
- Analyzer:
    - Needs Java 17 LTS to run (no longer a Multi Release jar!).
    - Support for being used in a native GraalVM application.
- Build:
    - Needs Java 25 LTS to build.
    - Use a Kotlin based file sorter to fix reproducibility issue.
- UDFs;
    - Dropping the Trino UDF
    - Dropping the ElasticSearch 7.x UDF (ES7 is EOL)
- New/improved detections:
    - Robot StatusCake (thanks to https://github.com/bdmendes)
    - Robot DatadogSynthetics (thanks to https://github.com/notflorian)
    - Browsers: HeyTapBrowser, Avira, Samsung Browser for Windows
    - Hacking tools: Assetnote, Openbullet, Acunetix
    - Anonymizer PrivacyWall
    - BugBounty cases
    - Google Gemini App on iOS
    - Handle escaped slashes like "Mozilla\/5.0"
    - Partially handle Useragents with removed spaces
    - Detect language code fragments.
    - Tolino eReaders
    - Fitage app (partial because much is hidden in a base64 block)
    - SamsungBrowser starts with "Samsung" but does not imply the brand Samsung

## Significant change happened in Apple iPads
Since about February 2025 the Apple iPads no longer are reported as a Tablet because their useragent has switched to reporting a Desktop:

A known device which was previously reporting these useragents

    Mozilla/5.0 (iPad; CPU OS 18_3 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Mobile/15E148
    Mozilla/5.0 (iPad; CPU OS 18_3_1 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko)

is now reporting this one

    Mozilla/5.0 (Macintosh; Intel Mac OS 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15

This last one is identical to an Apple Mac Desktop and this makes it impossible to determine that this is really a Tablet.

Currently (April 2025) it seems that this effect is different depending on the used browser. Browsers like Chrome, Edge, Opera, Aloha and Yandex still report `iPad Tablet`, but browsers like Safari, Brave, Firefox, DuckDuckGo and Arc Search report `MacOS Desktop`

---
## License
I'm publishing this under the Apache 2.0 license because I believe it is the best way to make these kinds of projects available to the world.

But do not underestimate how much work went into this. I have spent over a decade tuning this project to what you have now.

All I want to see in return is a little bit of gratitude from the people who use this.
If you are a home user/hobbyist/small business then a simple star on the project is enough for me. Seeing that people use and like the things I create is what I'm doing this for.
What also really helps are bug reports, headers from real/new devices/browsers that I have net yet seen before and discussions on things you think can be done better.

Despite there not being any obligation (because of the Apache 2.0 license); If you are a big corporation where my code really adds value to the products you make/sell then I would really appreciate it if you could do a small sponsor thing. Buy me lunch (€10), Buy me a game (€100) or what ever you think is the right way to say thank you for the work I have done.

[![If this project has business value for you then don't hesitate to support me with a small donation.](https://img.shields.io/badge/Sponsor%20me-via%20Github-darkgreen.svg)](https://github.com/sponsors/nielsbasjes)

    Yet Another UserAgent Analyzer
    Copyright (C) 2013-2026 Niels Basjes

    Licensed under the Apache License, Version 2.0 (the "License");
    you may not use this file except in compliance with the License.
    You may obtain a copy of the License at

    https://www.apache.org/licenses/LICENSE-2.0

    Unless required by applicable law or agreed to in writing, software
    distributed under the License is distributed on an "AS IS" BASIS,
    WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
    See the License for the specific language governing permissions and
    limitations under the License.
