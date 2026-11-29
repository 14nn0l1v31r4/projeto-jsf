import { describe, expect, it } from 'vitest'
import {
  calculateAnnualSavingsPercent,
  formatCentsBRL,
  formatCpf,
  getUtf8ByteLength,
  isValidCpf,
  stripDigits,
} from './format'

describe('format utilities', () => {
  it('formats cents into pt-BR currency with non-breaking space normalized', () => {
    expect(formatCentsBRL(5990)).toBe('R$ 59,90')
    expect(formatCentsBRL(152898)).toBe('R$ 1.528,98')
    expect(formatCentsBRL(0)).toBe('R$ 0,00')
  })

  it('masks and validates Brazilian CPF numbers accurately', () => {
    expect(stripDigits('529.982.247-25')).toBe('52998224725')
    expect(formatCpf('52998224725')).toBe('529.982.247-25')
    expect(formatCpf('529982')).toBe('529.982')

    expect(isValidCpf('529.982.247-25')).toBe(true)
    expect(isValidCpf('52998224725')).toBe(true)
    expect(isValidCpf('111.111.111-11')).toBe(false)
    expect(isValidCpf('529.982.247-26')).toBe(false)
    expect(isValidCpf('12345')).toBe(false)
  })

  it('measures UTF-8 byte length accurately for BCrypt 72-byte limit', () => {
    expect(getUtf8ByteLength('Senha123')).toBe(8)
    expect(getUtf8ByteLength('a'.repeat(72))).toBe(72)
    expect(getUtf8ByteLength('é'.repeat(37))).toBe(74)
  })

  it('calculates annual savings percentage against 12 monthly payments', () => {
    expect(calculateAnnualSavingsPercent(5990, 61098)).toBe(15)
    expect(calculateAnnualSavingsPercent(9990, 101898)).toBe(15)
    expect(calculateAnnualSavingsPercent(0, 0)).toBe(0)
  })
})
