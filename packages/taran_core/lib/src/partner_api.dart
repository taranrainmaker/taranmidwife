import 'api_client.dart';
import 'models.dart';
import 'partner_models.dart';

/// Pembungkus endpoint `/midwife/*` dan katalog untuk aplikasi mitra.
class PartnerApi {
  const PartnerApi(this.api);

  final ApiClient api;

  Future<PartnerProfileData> profile() async {
    final r = await api.send('GET', '/midwife/profile');
    return PartnerProfileData.fromJson(r['data'] as Map<String, dynamic>);
  }

  /// Hanya kolom yang diisi yang dikirim (server memakai aturan `sometimes`).
  /// NIK dikirim bila diisi ulang; server hanya mengembalikannya dalam bentuk samaran.
  Future<PartnerProfileData> saveProfile({
    String? nik,
    String? sipNumber,
    String? sipIssuer,
    String? sipExpiresOn,
    String? practiceArea,
  }) async {
    final body = <String, String>{
      if (nik != null && nik.isNotEmpty) 'nik': nik,
      if (sipNumber != null && sipNumber.isNotEmpty) 'sip_number': sipNumber,
      if (sipIssuer != null && sipIssuer.isNotEmpty) 'sip_issuer': sipIssuer,
      if (sipExpiresOn != null && sipExpiresOn.isNotEmpty) 'sip_expires_on': sipExpiresOn,
      if (practiceArea != null && practiceArea.isNotEmpty) 'practice_area': practiceArea,
    };
    final r = await api.send('PUT', '/midwife/profile', body: body);
    return PartnerProfileData.fromJson(r['data'] as Map<String, dynamic>);
  }

  Future<void> uploadDocument({
    required String type,
    required List<int> bytes,
    required String filename,
  }) async {
    await api.upload(
      '/midwife/documents',
      fileField: 'file',
      bytes: bytes,
      filename: filename,
      fields: {'type': type},
    );
  }

  /// Gagal 422 `INCOMPLETE_PROFILE` bila ada yang kurang; daftar kekurangan
  /// ada di `ApiException.missing`.
  Future<PartnerProfileData> submitVerification() async {
    final r = await api.send('POST', '/midwife/verification/submit');
    return PartnerProfileData.fromJson(r['data'] as Map<String, dynamic>);
  }

  Future<PartnerOfferings> offerings() async {
    final r = await api.send('GET', '/midwife/offerings');
    return PartnerOfferings.fromJson(r['data'] as Map<String, dynamic>);
  }

  Future<PartnerOfferings> saveOfferings(PartnerOfferings o) async {
    final r = await api.send('PUT', '/midwife/offerings', body: o.toJson());
    return PartnerOfferings.fromJson(r['data'] as Map<String, dynamic>);
  }

  Future<List<ServiceItem>> services() async {
    final r = await api.send('GET', '/services', auth: false);
    return (r['data'] as List? ?? const [])
        .map((e) => ServiceItem.fromJson(e as Map<String, dynamic>))
        .toList();
  }

  Future<List<AreaItem>> areas() async {
    final r = await api.send('GET', '/areas', auth: false);
    return (r['data'] as List? ?? const [])
        .map((e) => AreaItem.fromJson(e as Map<String, dynamic>))
        .toList();
  }
}
