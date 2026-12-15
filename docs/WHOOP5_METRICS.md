# WHOOP 5 metric evidence for EPOCH HEALTH 8.0.6

Research snapshot · 2026-12-15 · #48

## What to solve first

The owner's standard heart-rate stream works and sometimes supplies beat intervals. The bounded history trial recorded command acceptance, no transfer start and zero record frames. A metadata reply establishes neither available biometric fields nor permission to transfer them. A better decoder cannot recover those missing frames.

[Tether #59](https://github.com/vmenon04/tether/pull/59) reports successful history reads on one Mac-connected 50.44.1.0 band after official app use. [OpenStrap #673](https://github.com/OpenStrap/edge/issues/673) describes a different outcome on 50.43.1.0. Neither establishes subscription-independent history on this unit. [WHOOP firmware notes](https://support.whoop.com/s/article/WHOOP-5-0-MG-Firmware-Release-Notes?language=en_US) identify the version, without a public BLE contract.

One diagnostic difference worth testing offline is timing. Radio.kt starts the 15-second trial before four notification subscriptions. [Edge](https://github.com/OpenStrap/edge/blob/415e32bfb8882e88c822c9e6b8d5caa2d9c87472/lib/ble/ble_engine.dart#L6776) tracks a distinct wait for the first start marker. The old report cannot establish time left after setup. Simulate delayed subscriptions and record elapsed times for setup, request, response and first record separately. Keep the one-shot limit intact. No new request, cursor change, firmware modification or account access is part of this research.

## Field dictionary

These are community hypotheses for 124-byte layout 18 records only. Offsets are zero-based from the start of the full Gen5 frame including its eight-byte header. Numeric words are little-endian. Compare [wearable5.0 schema](https://github.com/LeonardSEO/wearable5.0/blob/a43505fa7357675ae4e48250188ce875cccf38b6/python/whoop5/whoop5_protocol.json#L306-L345) and [OpenStrap decoder](https://github.com/OpenStrap/protocol/blob/0a7160d4a6101ea5adb34a0fd3529f61a8039d7f/lib/src/gen5_records.dart#L158-L381). Agreement may reflect shared research. No fields below have passed local history validation.

| Signal | Candidate mapping | Acceptance and interpretation |
|---|---|---|
| Time | 15, unsigned 32-bit seconds | Compare with overlapping phone observations. Preserve receipt time separately. Reject duplicates and discontinuities. |
| Pulse | 22, beats/minute | Compare aligned seconds to live HRS. Never fill gaps with zero. |
| Beat intervals | 23 count, up to four 16-bit values starting at 24 | Reported milliseconds. Standard BLE 2A37 instead uses 1/1024 second. A 1024 raw value means 1024 ms in R18 versus 1000 ms in HRS. Keep sources separate. |
| Movement | 41 dynamic acceleration, 45/49/53 axis summaries | Test stationary, walking and arm-only motion. These summaries are distinct from raw motion sequences. |
| Steps | 57, unsigned 16-bit cumulative candidate | Test separately against field 61. Compare increments to counted walks, independent of HR. Reject resets, gaps and ambiguous wraps. Retain partial label on incomplete days. |
| Wrist temperature | 73, hundredths of °C | OpenStrap uses signed values and flags −5000 as invalid. The other schema uses unsigned with a range check. Prefer signed plus explicit sentinel rejection. Exclude nonwear and auxiliary temperatures at 69/71. Compare nightly medians with the same wrist’s baseline. |
| Optical quality | 75/77/79, status words | Investigate saturation flags before accepting optical estimates. These are not sleep stages. |
| Sleep state | 81, bits 4–5 | OpenStrap interprets 0 awake, 1 still, 2 asleep, 3 up. Compare transitions to observed times. Do not automatically shift onset by a fixed delay. |
| Oxygen saturation | 82, candidate reading or status | wearable5.0 groups plausible values in overnight bursts. OpenStrap considers the encoding unresolved. Preserve unknown codes and require independent comparison before displaying percentages. |

Historical.kt currently rejects an entire candidate on invalid pulse or RR. Before importing other metrics, separate structural validity from individual field validity. A valid frame may carry temperature without valid HR. Keep invalid beats out of successive differences and never bridge rejected intervals.

## Calculations and differences

[WHOOP API v2](https://developer.whoop.com/api/) documents account-authorized outputs, including stage durations and recovery fields. It supplies neither direct BLE history nor a complete scoring implementation. [WHOOP 101](https://developer.whoop.com/docs/whoop-101/) describes the score meanings.

| Metric | Calculation or input needed | EPOCH decision |
|---|---|---|
| HRV | RMSSD in ms = square root of the mean squared differences between adjacent valid beat intervals | Median of screened five-minute blocks. Show coverage. Keep SDNN and RR spread separate. WHOOP’s [overnight selection](https://support.whoop.com/s/article/Heart-Rate-Variability-HRV-Insights-WHOOP-Metrics?language=en_US) can produce a different result. |
| Respiratory rate | Estimate breathing-related modulation of beat timing. In contiguous quiet windows, resample beat intervals, remove drift, find a clear spectral peak and multiply Hz by 60. | Test offline first. Reject gaps, motion and ambiguous peaks. RR intervals are not breaths. See [experimental method](https://github.com/LeonardSEO/wearable5.0/blob/a43505fa7357675ae4e48250188ce875cccf38b6/python/whoop5/experimental.py#L113-L169). |
| Resting HR | Overnight resting pulse in bpm | EPOCH uses median pulse across inferred sleep minutes. Compare window definitions before adopting offsets. |
| Sleep performance | [WHOOP](https://support.whoop.com/s/article/WHOOP-Sleep?language=en_US) combines sufficiency, consistency, efficiency and sleep stress. Efficiency needs both sleep and time in bed. | Inferred sleep score currently caps asleep minutes divided by need at 100%. Do not infer time in bed from BLE uptime. |
| Sleep debt | Current weekly balance = max(0, prior balance + 465 − observed minutes), reset Monday by local wake date | Keep the requested calendar display distinct from Pulsr’s need of 465 plus 25% of prior three shortfalls capped at 90 extra minutes. Missing nights add nothing. |
| Sleep stages | A time-aligned pulse and motion model needs reference labels for each epoch | No substitution of band state for stages. Nightly stage totals cannot validate timing. Compare against polysomnography using per-stage recall and confusion matrices on held-out wearers. See [validation study](https://pubmed.ncbi.nlm.nih.gov/28838130/). |
| Recovery | [WHOOP](https://support.whoop.com/s/article/WHOOP-Recovery?language=en_US) compares multiple sleep and cardiovascular inputs to individual norms | Scores.kt uses 30 days of matching history, weighted log variability, inverted resting pulse and sleep, then a logistic transform. Inferred nights use RR spread. The reported RMSSD does not feed this score. |
| Strain and zones | [WHOOP](https://support.whoop.com/s/article/WHOOP-Strain) includes cardiovascular and muscular load | EPOCH aggregates minutes for Banister TRIMP and maps load to 21 × (1 − exp(−TRIMP / 125)). Zones use fractions of maximum HR. Compare reserve-based zones independently. Pulse alone cannot measure lifting load. |
| Stress | Activity and context affect interpretation | EPOCH's 0–3 indicator reflects pulse elevation over resting pulse. Do not infer emotional stress from it. |
| Healthspan | [WHOOP](https://support.whoop.com/s/article/Healthspan-WHOOP-Age-Pace-of-Aging-Guide?language=en_US) describes longer-term contributors | Missing strength, steps, VO₂ max and lean mass cannot be replaced with zero. No validated R18 source for BP, ECG or those fitness estimates. |

## Evidence and test priority

[LeonardSEO’s comparison](https://github.com/LeonardSEO/wearable5.0/tree/a43505fa7357675ae4e48250188ce875cccf38b6#metrics-checked-against-whoop) reports one wearer, up to 31 nights, with mean discrepancies of 1.69 ms for HRV, 0.17 breaths/min for breathing, 0.10 °C for wrist temperature on 29 nights and 0.72 percentage points for SpO₂. These measure agreement with WHOOP outputs on that dataset. They do not establish physiological accuracy. Resting pulse ran 4.7 bpm low. Their [score comparisons](https://github.com/LeonardSEO/wearable5.0/blob/a43505fa7357675ae4e48250188ce875cccf38b6/re/SCORE_MODELS.md) show substantially weaker generalization for recovery. Keep Pulsr defaults unchanged.

1. Test synthetic frames with invalid fields, missing beats, old timestamps, duplicates and status codes. Compare HR and interval units before any score migration.
2. Validate the respiratory estimator with synthetic known frequencies and rejection tests using existing HRS inputs. No history transfer needed for this experiment.
3. When consented records exist, align HR first, then temperature, states and counted walks. Keep oxygen gated. Record firmware, coverage, bias and absolute error separately.
4. Require independent reference labels before populating the stage graph. Keep every provisional estimator versioned and outside established baselines.
