import { FormControl } from '@angular/forms';
import { emailFormat } from './email-format.validator';
import { passwordCriteria } from './password-criteria.validator';
import { usernameFormat } from './username-format.validator';

describe('emailFormat', () => {
  it('accepts a normal address', () => {
    expect(emailFormat(new FormControl('zoki@example.com'))).toBeNull();
  });

  it('rejects an address without a domain ending', () => {
    expect(emailFormat(new FormControl('zoki@example'))).toEqual({ emailFormat: true });
  });

  it('rejects an address with spaces or without @', () => {
    expect(emailFormat(new FormControl('zoki example@mail.com'))).toEqual({ emailFormat: true });
    expect(emailFormat(new FormControl('zoki.example.com'))).toEqual({ emailFormat: true });
  });

  it('leaves an empty value to the required validator', () => {
    expect(emailFormat(new FormControl(''))).toBeNull();
  });
});

describe('passwordCriteria', () => {
  it('accepts a password that meets every rule', () => {
    expect(passwordCriteria(new FormControl('Secret123'))).toBeNull();
  });

  it('rejects a short password', () => {
    expect(passwordCriteria(new FormControl('Ab1'))).toEqual({ passwordCriteria: true });
  });

  it('rejects a password without an uppercase letter, lowercase letter or digit', () => {
    expect(passwordCriteria(new FormControl('secret123'))).toEqual({ passwordCriteria: true });
    expect(passwordCriteria(new FormControl('SECRET123'))).toEqual({ passwordCriteria: true });
    expect(passwordCriteria(new FormControl('SecretSecret'))).toEqual({ passwordCriteria: true });
  });

  it('rejects a password longer than 72 characters', () => {
    expect(passwordCriteria(new FormControl('Aa1' + 'x'.repeat(70)))).toEqual({
      passwordCriteria: true,
    });
  });
});

describe('usernameFormat', () => {
  it('accepts letters, digits, dot, underscore and hyphen', () => {
    expect(usernameFormat(new FormControl('zoki_1.2-x'))).toBeNull();
  });

  it('rejects too short names and names with spaces or other symbols', () => {
    expect(usernameFormat(new FormControl('ab'))).toEqual({ usernameFormat: true });
    expect(usernameFormat(new FormControl('zoki zoki'))).toEqual({ usernameFormat: true });
    expect(usernameFormat(new FormControl('zoki@'))).toEqual({ usernameFormat: true });
  });
});
