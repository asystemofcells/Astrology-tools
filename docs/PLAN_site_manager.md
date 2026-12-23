# Plan: the app she runs the website from

23 December 2026. A plan to decide on. Nothing here is built.

## What it is for
Shashwata changes her own website from her phone, without Madhav, GitHub or a password. Later the same thing, with a plain website, becomes a product for other people who sell a service.

## The smallest version that is useful to her
Three things. The website already keeps each of them in a small file of its own, so nothing on the site has to be rebuilt first.

| She opens | She does | File it changes |
|---|---|---|
| **My hours** | Ticks the days and times she sees people. "Away until…" closes the booking page for those days. | `site/content/hours.json` |
| **Write** | Writes a post in Hindi or English, sees it as the page will look, publishes it. | `site/content/blog/` |
| **Read and approve** | Reads one guide page at a time and taps "This is right", or says what is wrong. The "draft" note leaves that page. | the `approved` list in `site/content/guide.json` |

The third is the most useful now: every guide page waits for her reading, and a phone is where she will do it.

Every change shows a preview, then **Publish**, then **Undo**. Large type, Hindi first, the colours of the website and the Panchang app. A post stays on her phone until she publishes it, because the repository is public.

Second round: services and fees, a notice across the top of the site, a photograph, and how many people tapped WhatsApp this week.

## How it works
1. She presses Publish. The app sends the change to a small service on Cloudflare, beside the website.
2. The service checks it (only these three files, only the right shape) and saves it to the repository as a new version.
3. Cloudflare builds the site again and the change is live after a few minutes. If the build fails, the old site stays up and she is told.

**Signing in:** Madhav opens a one-time link on her phone and it stays signed in. He can switch a lost phone off. No password to remember or to steal.
**Who holds the key to the repository:** only the service, never the phone, and it can touch this one repository.
**Undo:** every version is kept, so any change can be taken back.
**Cost:** the website and the service fit Cloudflare's free plan, which includes 3,000 build minutes a month.

## Three ways to make it

| | What she gets | For | Against |
|---|---|---|---|
| **A. A page on her home screen (recommended)** | An icon on her phone that opens the app | Works on her Android phone and on Madhav's computer. Changes reach her at once, with no store review. The same screens go into a Play app for the product. | Needs internet, as any way of changing a website does. |
| B. An Android app from the start | The same, from Play | Is already the product's final form | A second store listing, a review and an update for every small change, before anyone knows what she needs |
| C. Pages CMS, a free ready-made editor | A web form, by email invitation, no GitHub account | Nothing to build | English forms that show file fields. No "approve", no "away until". Another company gets write access to the repository. |

It must not go inside the Panchang app: that app promises that it has no internet access.

## Why A, and what it does for the product
She is the first customer. When she can run her site for a month without asking for help, the parts that are only hers (Panchang, guide, languages) come off, and what remains is the product:
1. A plain website with services, hours, one or two products, posts and WhatsApp booking.
2. A set-up page: name, number, colours, address. It makes the copy of the site.
3. One Play app for every owner, which links to their site with the same one-time link. One app for all, and not a copy for each customer, also suits Google's rule that apps must not repeat each other.

## Order of work
1. The website moves to Cloudflare (under way in its own task). The rest depends on it.
2. The service, with tests that it can change those three files and nothing else.
3. The three screens. Madhav tries them on a copy of the site.
4. Her phone, with Madhav beside her for the first post.

## What Madhav decides or does
- Yes or no to way A and to these three things first.
- Creates the key that lets the service save to this repository (GitHub, a few taps, limited to this one repository).
- Opens the one-time link on her phone.

## Checked on
Pages CMS: collaborators sign in by email and need no GitHub account (pagescms.org/docs/configuration/collaborators, read 23 December 2026). Cloudflare build minutes: developers.cloudflare.com/workers/ci-cd/builds/limits-and-pricing (copy of 22 December 2026). Google's advice on template apps: support.google.com/googleplay/android-developer/answer/15884185 (copy of 26 November 2026).
