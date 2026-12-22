#!/usr/bin/env node

/**
 * Summarize the grab requests in a JMeter JTL result file.
 *
 * Usage:
 *   node summarize_jtl.mjs result-run1.jtl
 *
 * The setup thread group also logs in students and writes login samples to the
 * same JTL. Only samples whose label starts with "grab-" are included in the
 * performance metrics so the measured values match the formal grab test.
 */

import fs from 'node:fs'

const file = process.argv[2]
if (!file) {
  console.error('Usage: node summarize_jtl.mjs <result.jtl>')
  process.exit(1)
}

const text = fs.readFileSync(file, 'utf8').replace(/^\uFEFF/, '')
const rows = parseCsv(text)
if (rows.length < 2) {
  console.error(`No data rows found in ${file}`)
  process.exit(1)
}

const header = rows.shift().map((name) => name.trim())
const labelIndex = header.indexOf('label')
const elapsedIndex = header.indexOf('elapsed')
const timestampIndex = header.indexOf('timeStamp')
if (labelIndex < 0 || elapsedIndex < 0 || timestampIndex < 0) {
  console.error('Expected JTL columns: label, elapsed, timeStamp')
  process.exit(1)
}

const expectedBusinessLabels = new Set([
  'grab-CLASS_FULL',
  'grab-TIME_CONFLICT',
  'grab-COURSE_DUPLICATE',
  'grab-ALREADY_ENROLLED',
])

const grabSamples = []
const labelCounts = new Map()
let ignoredSamples = 0

for (const row of rows) {
  if (row.length === 0) continue
  const label = row[labelIndex] ?? ''
  if (!label.startsWith('grab-')) {
    ignoredSamples += 1
    continue
  }
  const elapsed = Number(row[elapsedIndex])
  const timestamp = Number(row[timestampIndex])
  if (!Number.isFinite(elapsed) || !Number.isFinite(timestamp)) continue
  grabSamples.push({ label, elapsed, timestamp })
  labelCounts.set(label, (labelCounts.get(label) ?? 0) + 1)
}

if (grabSamples.length === 0) {
  console.error('No grab-* samples found. Check the JTL labels and that the test ran.')
  process.exit(1)
}

const elapsedValues = grabSamples.map((sample) => sample.elapsed).sort((a, b) => a - b)
const total = grabSamples.length
const success = labelCounts.get('grab-SUCCESS') ?? 0
const serverErrors = labelCounts.get('grab-5xx') ?? 0

let businessFailures = 0
let unexpected = 0
for (const [label, count] of labelCounts) {
  if (label === 'grab-SUCCESS') continue
  if (label === 'grab-5xx') continue
  if (expectedBusinessLabels.has(label)) {
    businessFailures += count
  } else {
    unexpected += count
  }
}

const firstTimestamp = Math.min(...grabSamples.map((sample) => sample.timestamp))
const lastEndTimestamp = Math.max(
  ...grabSamples.map((sample) => sample.timestamp + sample.elapsed)
)
const wallSeconds = Math.max((lastEndTimestamp - firstTimestamp) / 1000, 0.001)
const tps = total / wallSeconds
const average = elapsedValues.reduce((sum, value) => sum + value, 0) / total

console.log(`JTL: ${file}`)
console.log(`grab requests: ${total}`)
console.log(`grab-SUCCESS: ${success}`)
console.log(`business failures: ${businessFailures}`)
console.log(`5xx: ${serverErrors}`)
console.log(`unexpected responses: ${unexpected}`)
console.log(`ignored non-grab samples (setup): ${ignoredSamples}`)
console.log(`average: ${average.toFixed(2)} ms`)
console.log(`P50: ${percentile(elapsedValues, 50).toFixed(2)} ms`)
console.log(`P95: ${percentile(elapsedValues, 95).toFixed(2)} ms`)
console.log(`P99: ${percentile(elapsedValues, 99).toFixed(2)} ms`)
console.log(`wall clock (first grab start to last grab end): ${wallSeconds.toFixed(3)} s`)
console.log(`throughput: ${tps.toFixed(2)} req/s`)
console.log('labels:')
for (const [label, count] of [...labelCounts.entries()].sort(([a], [b]) => a.localeCompare(b))) {
  console.log(`  ${label}: ${count}`)
}

function percentile(sortedValues, p) {
  const index = Math.max(0, Math.ceil((p / 100) * sortedValues.length) - 1)
  return sortedValues[index]
}

function parseCsv(input) {
  const records = []
  let record = []
  let field = ''
  let quoted = false

  for (let i = 0; i < input.length; i += 1) {
    const character = input[i]
    if (quoted) {
      if (character === '"') {
        if (input[i + 1] === '"') {
          field += '"'
          i += 1
        } else {
          quoted = false
        }
      } else {
        field += character
      }
    } else if (character === '"') {
      quoted = true
    } else if (character === ',') {
      record.push(field)
      field = ''
    } else if (character === '\n' || character === '\r') {
      if (character === '\r' && input[i + 1] === '\n') i += 1
      record.push(field)
      records.push(record)
      record = []
      field = ''
    } else {
      field += character
    }
  }

  if (field.length > 0 || record.length > 0) {
    record.push(field)
    records.push(record)
  }
  return records.filter((item) => item.length > 1 || item[0] !== '')
}
