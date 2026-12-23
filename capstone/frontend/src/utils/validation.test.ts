import { isValidIsoDate, validateRegister, validateTask, LIMITS } from './validation';

describe('validateTask', () => {
  const valid = { title: 'Ship it', description: '', status: 'TODO' as const, dueDate: '' };

  it('accepts a minimal valid task', () => {
    expect(validateTask(valid)).toEqual({});
  });

  it('requires a non-blank title', () => {
    expect(validateTask({ ...valid, title: '   ' }).title).toBe('Title is required');
  });

  it('enforces the title and description limits from the spec', () => {
    expect(validateTask({ ...valid, title: 'x'.repeat(LIMITS.titleMax) }).title).toBeUndefined();
    expect(validateTask({ ...valid, title: 'x'.repeat(LIMITS.titleMax + 1) }).title).toBeDefined();
    expect(
      validateTask({ ...valid, description: 'x'.repeat(LIMITS.descriptionMax + 1) }).description,
    ).toBeDefined();
  });

  it('rejects an invalid due date', () => {
    expect(validateTask({ ...valid, dueDate: '2025-02-30' }).dueDate).toBe('Enter a valid date');
  });
});

describe('validateRegister', () => {
  it('accepts boundary lengths', () => {
    expect(
      validateRegister({ username: 'abc', password: '12345678', confirmPassword: '12345678' }),
    ).toEqual({});
  });

  it('rejects a username longer than 50 characters', () => {
    const errors = validateRegister({
      username: 'u'.repeat(51),
      password: '12345678',
      confirmPassword: '12345678',
    });
    expect(errors.username).toBeDefined();
  });
});

describe('isValidIsoDate', () => {
  it.each([
    ['2025-01-31', true],
    ['2024-02-29', true],
    ['2025-02-29', false],
    ['31/01/2025', false],
    ['', false],
  ])('%s -> %s', (value, expected) => {
    expect(isValidIsoDate(value)).toBe(expected);
  });
});
