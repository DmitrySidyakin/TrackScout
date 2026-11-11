package flow.network.api

import java.io.IOException

/** A rutracker.org request was answered with a Cloudflare browser check instead of the page. */
class CloudflareChallengeException(url: String) : IOException("Cloudflare check required: $url")
