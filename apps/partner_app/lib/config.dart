class AppConfig {
  static const apiBaseUrl = String.fromEnvironment(
    'API_BASE_URL',
    defaultValue: 'https://midwife.taranrainmaker.my.id/api/v1',
  );
}
