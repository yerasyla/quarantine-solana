# Try it · Wallet examples

Tap a card to open a real snapshot from December 14, 2026. Use Copy then Paste and Screen wallet to request fresh data. No wallet connection is required. Never transfer money to the examples.

**Direct OFAC address match. Two nonzero frozen token accounts, each holding 0.01 units.**

`42RLPACwZPx3vYYmxSueqsogfynBDqXK298EDsNoyoHi`

**No direct match in the local list. PublicAML reports inbound exposure. Six nonzero frozen balances. See the same 82,030 USDT transfer from the other side.**

`2ojv9BAiHUrvsm9gxDe7fJSzbNZSJcxZvf8dqmWGHG8S`

**Outgoing link to a now-listed address. No direct list match. The outbound link is reported separately from the inbound score.**

`FPN77FZGMGLNQgJuK78XFenRtvuF3i63FwLVoS4QdZ6V`

Screens show current designations separately from past activity. Live results can change.

# Quarantine · Mainnet tests

Tap a saved example in **Transaction** to replay actual mainnet data. Only the sixth example needs live Solana RPC. No transfer or wallet connection is necessary. Never send money to a sample address.

## 1. 82,030 USDT · listed sender

Source token owner matches a SOL address on the December 14, 2026 OFAC snapshot. The transfer is from 2021 and predates the listing. The fee payer differs from the token owner. Try Check owners online for a separate PublicAML result.

[Solscan · 2021-12-16T16:39:20+00:00](https://solscan.io/tx/47jWYydyYUG8RCrv1NhvKqMvPbaVpqR6wbr7CHKc1JKViPZkVDH54rBvit1CXb95iAGiSxHej7mTaQQb25ishHL1)

`47jWYydyYUG8RCrv1NhvKqMvPbaVpqR6wbr7CHKc1JKViPZkVDH54rBvit1CXb95iAGiSxHej7mTaQQb25ishHL1`

## 2. 10 USDT · listed recipient

The receiving account belongs to a listed address. Do not infer that the sender is listed. An additional SOL leg relates to account creation.

[Solscan · 2021-12-16T16:01:22+00:00](https://solscan.io/tx/vsV5Z6gZCLFEKwsUnj5VzEcRzfM9uzm9VJJTH8NV5UMDPKBY2kPwvX9YMYC8pJvxahgW8hL2U3w1B1MkZoenkFw)

`vsV5Z6gZCLFEKwsUnj5VzEcRzfM9uzm9VJJTH8NV5UMDPKBY2kPwvX9YMYC8pJvxahgW8hL2U3w1B1MkZoenkFw`

## 3. 0.182786 USDC · no local match

No owner matched this limited snapshot. This is not a safety determination.

[Solscan · 2026-12-14T07:34:24+00:00](https://solscan.io/tx/5pbAqppJtTBMHgLe8DViq5jKzzrNCyj1C3ZcVfZCvYci9eyfZN2sN5YLQMUVBk87dDA972DMezEZvNtZYnA6bLQf)

`5pbAqppJtTBMHgLe8DViq5jKzzrNCyj1C3ZcVfZCvYci9eyfZN2sN5YLQMUVBk87dDA972DMezEZvNtZYnA6bLQf`

## 4. 58,950 USDC · owner unknown

Historical token balances omit the owners. Neither an authority nor the fee payer should be silently substituted.

[Solscan · 2021-11-04T13:07:59+00:00](https://solscan.io/tx/5nsKwjSiBaVHKa26JzRHd4BsLRLg6aK1oARvKtzGMzp98QsWRaUkkuB7zfhzitrEoxEdYvVAbacVu9V3r927qYxx)

`5nsKwjSiBaVHKa26JzRHd4BsLRLg6aK1oARvKtzGMzp98QsWRaUkkuB7zfhzitrEoxEdYvVAbacVu9V3r927qYxx`

## 5. Freeze instruction · no transfer

A token account was frozen. There is no supported transfer instruction to screen.

[Solscan · 2026-12-09T05:47:41+00:00](https://solscan.io/tx/2UrbGStDmPvqJggS3vxDsvDn6EBQNPy8rQsHs4vNkBzub4uRTvXRqy5TzaLJ1VAamEnaVrrvwfjy97JUZMd82Cdx)

`2UrbGStDmPvqJggS3vxDsvDn6EBQNPy8rQsHs4vNkBzub4uRTvXRqy5TzaLJ1VAamEnaVrrvwfjy97JUZMd82Cdx`

## 6. 50,009.99 USDT · live only

Paste this signature in Transaction. Expect a listed sender, independently fetched from mainnet. Public price history may not cover 2021.

[Solscan · 2021-12-16T16:19:44+00:00](https://solscan.io/tx/55jcgaMZQJbKsTCi1mdbi8qdady3dtr7cxfwve5nettzCmzSv5FgCs1SiC2e7cpLbUCLvmPUD4dNjF9Skt7Cpvst)

`55jcgaMZQJbKsTCi1mdbi8qdady3dtr7cxfwve5nettzCmzSv5FgCs1SiC2e7cpLbUCLvmPUD4dNjF9Skt7Cpvst`

## Data sources

[Solana RPC](https://solana.com/docs/rpc/http/gettransaction) · [PublicAML](https://publicaml.org/api/) · [OFAC](https://ofac.treasury.gov/sanctions-list-service) · [CoinGecko](https://www.coingecko.com/en/api)

Only three SOL identifiers were extracted from SDN.CSV and SDN_COMMENTS.CSV for this static snapshot. The online check sends public addresses to a third party and is optional. A current match is for review only.