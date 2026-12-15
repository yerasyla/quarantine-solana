# Quarantine for Seeker

**[Install Quarantine from the Solana dApp Store](https://quarantine-solana.web.app/store)** · Live on Seeker · v1.2.1

**A client paid you 82,030 USDT in 2021. Their wallet was listed later. What does that mean for yours?** Quarantine helps people who get paid on Solana check a sender, trace a receipt and estimate how much value needs review. It keeps three questions separate. Is this address listed? Is there a reported connection? Which token accounts are frozen?

[Watch the 84-second demo](https://youtu.be/2Y1z1dNRH3w) · [Download the original Long Tail APK (v1.2)](https://github.com/yerasyla/quarantine-solana/releases/download/v1.2.0/Quarantine-1.2.apk?download=1) · [Real addresses and receipts](TESTS.md) · [Long Tail Seeker track](https://superteam.fun/earn/listing/long-tail-seeker-mobile-apps-with-coingecko-data/)

<img src="docs/home.png" width="23%" alt="Wallet entry"> <img src="docs/exposure.png" width="23%" alt="Indirect exposure"> <img src="docs/frozen.png" width="23%" alt="Frozen balances and USD coverage"> <img src="docs/receipt.png" width="23%" alt="Listed sender and historical valuation">

## First run

1. On Seeker, install the store release and review the terms on first launch. For the original hackathon build, use the v1.2 APK on Android 8 or later. For the signing flow use a compatible wallet on Seeker, or the official [Fake Wallet](https://github.com/solana-mobile/mobile-wallet-adapter/releases) on an Android emulator. No funds are required.
2. Tap **Connect my wallet**, authorize the connection, then tap **Sign message to verify**. Check the local verification result. Tap **Screen wallet** to request a live report.
3. Under **Try it!**, open **Linked, not directly listed**. Compare the address check with the exposure signal, then scroll to holdings to see which balances can be priced. Tap **See the transfer** to inspect the 2021 payment. The later listing does not establish wrongdoing at payment time.
4. Flag the receipt for local review. Open **Watch** to monitor a public receiving wallet on Android. Never send funds to demo addresses.

## How Coingecko API is used

[Data provided by CoinGecko](https://www.coingecko.com/en/api). The app estimates what is at stake in USD. The wallet report uses `/simple/price` for SOL, USDC and USDT, totals priced balances, separates priced frozen value and discloses coverage. Transaction reports use `/coins/{id}/market_chart/range` to value transfers near the block time. A historical quote is an estimate, not a conversion at today's price. In the saved 82,030 USDT case, a $1.000476 quote gives $82,069.06. Unknown prices remain unknown.

The APK calls public endpoints without credentials. Historical sample prices were fetched separately using Analyst access and packaged as observations in `quotes.json`. There is no key or authenticated traffic in the client. Live public requests can be rate limited.

## How Solana Mobile is used

The submission uses the official Kotlin Compose Minimal scaffold from `npx solana-mobile@latest create`. Quarantine's screening features were ported into this scaffold during Long Tail in December 2026. Seeker Connect uses Mobile Wallet Adapter for mainnet authorization and message signing. The app checks the Ed25519 proof against the connected public key and a fresh random challenge on-device, then requests disconnection. Verification fills the address field. Looking up someone else's address never requires a signature. Android background jobs and notifications provide an optional watch inbox.

Quarantine never signs transactions, moves or freezes assets. A flag is a review reminder. This preview does not create deposit accounts or enforce holds.

## Try the app

Start with Wallet. Paste a public address or Solscan account link. Live checks send the address to Solana RPC and PublicAML. Tapping one of the three Try it examples loads a local snapshot from 14 December 2026. Copy preserves the original base58 capitalization. Use Check live to compare with current data.

The report separates direct list matches, provider exposure signals and frozen balances. It checks nonzero SPL and Token-2022 holdings against the bundled address list and lets you send an individual mint to PublicAML for a separate designation check. Token accounts can be frozen for many reasons. Neither a freeze nor a historical link proves the holder is sanctioned. No attribution to particular units of a fungible token is possible. CoinGecko spot estimates cover SOL, USDC and USDT only. These quotes do not establish that a balance can be sold.

Use Transaction to replay five real receipts without a wallet, or paste a signature or Solscan transaction URL. A saved transaction uses its local snapshot even when pasted. Check owners online sends up to six public owner addresses to [PublicAML](https://publicaml.org/api/). Use the shared evidence option only when comfortable disclosing all transaction and address details.

Watch accepts one public wallet. Enable notifications if desired. Opting into additional checks sends resolved direct sender addresses to PublicAML. Registered jobs are scheduled roughly every 15 minutes subject to Android constraints. Press Scan now for a manual check. You can clear the watch and inbox without deleting individual flags. The 25 most recent inbox entries are retained in private unencrypted app storage. No private keys or credentials are required.

## Coverage

- [Solana RPC](https://solana.com/docs/rpc/http/gettransaction) supplies finalized parsed system and SPL transfers. Owners are resolved from the pre/post token balances. Unavailable owners remain unknown. The app includes inner transfers so rent deposits, program intermediaries and swaps may be shown. Presence in a transaction alone does not establish authorship.
- A watch scan checks the wallet and up to three existing token accounts for each of USDT and USDC, six recent signatures per address, six unseen transactions total per pass. Public RPC, rate limits, closed accounts, complex transactions and high activity can cause omissions. This is a sample of recent activity, never a full ledger.
- The static December 14, 2026 [OFAC](https://ofac.treasury.gov/sanctions-list-service) snapshot covers only three addresses explicitly tagged SOL in SDN.CSV and SDN_COMMENTS.CSV. Regenerate before relying on an updated list. PublicAML online checks are separate and coverage is partial. No result signifies legal clearance. Timing matters when reading historical transfers.
- Market data provided by [CoinGecko](https://www.coingecko.com/en/api). Stored examples include historical USD points from the Analyst coin market chart range. Live records request historical public prices for SOL, USDT and USDC for up to four legs. History may be unavailable. No API key is bundled.

## Build

Use Android SDK 37 and Java 21. Run ./gradlew :app:testDebugUnitTest :app:assembleDebug and install app/build/outputs/apk/debug/app-debug.apk on your test device. No environment variables are needed. See `.env.example`.
