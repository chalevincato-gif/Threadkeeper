export function validRewardChoices(values: readonly string[]): boolean {
  const clean = values.map(value => value.trim())
  return clean.length >= 1 && clean.length <= 3 && clean.every(value => value.length > 0 && value.length <= 300)
    && new Set(clean.map(value => value.toLocaleLowerCase('en'))).size === clean.length
}
