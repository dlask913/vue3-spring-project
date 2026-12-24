export const required = message => value =>
  !!String(value ?? '').trim() || message
