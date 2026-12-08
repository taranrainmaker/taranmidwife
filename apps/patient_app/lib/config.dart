class AppConfig {
  static const apiBaseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'https://midwife.taranrainmaker.my.id/api/v1',
  );
  static const privacyUrl = String.fromEnvironment(
    'PRIVACY_URL',
    defaultValue: 'https://midwife.taranrainmaker.my.id/kebijakan-privasi',
  );
  static const deletionUrl = String.fromEnvironment(
    'DELETION_URL',
    defaultValue: 'https://midwife.taranrainmaker.my.id/hapus-akun',
  );
}
