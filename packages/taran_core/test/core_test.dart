import 'package:flutter_test/flutter_test.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';
import 'package:taran_core/taran_core.dart';

const _json = {'content-type': 'application/json'};

void main() {
  test('mengirim token dan mengurai respons', () async {
    final tokens = MemoryTokenStore();
    await tokens.write('abc');
    late http.Request seen;
    final client = MockClient((req) async {
      seen = req;
      return http.Response('{"user":{"id":1}}', 200, headers: _json);
    });
    final api = ApiClient(baseUrl: 'https://x.test/api/v1', tokens: tokens, httpClient: client);
    final r = await api.send('GET', '/me');
    expect(seen.headers['Authorization'], 'Bearer abc');
    expect(seen.url.toString(), 'https://x.test/api/v1/me');
    expect((r['user'] as Map)['id'], 1);
  });

  test('galat 422 diurai menjadi pesan per kolom', () async {
    final client = MockClient((req) async => http.Response(
        '{"message":"x","errors":{"email":["salah"]}}', 422,
        headers: _json));
    final api = ApiClient(baseUrl: 'https://x.test/api/v1', tokens: MemoryTokenStore(), httpClient: client);
    try {
      await api.send('POST', '/auth/login', body: {}, auth: false);
      fail('harus melempar');
    } on ApiException catch (e) {
      expect(e.status, 422);
      expect(e.fieldErrors['email'], ['salah']);
      expect(e.displayMessage, 'salah');
    }
  });

  test('401 menghapus token dan memanggil onUnauthorized', () async {
    final tokens = MemoryTokenStore();
    await tokens.write('abc');
    var called = false;
    final client = MockClient((req) async => http.Response('{"message":"Unauthenticated."}', 401, headers: _json));
    final api = ApiClient(
      baseUrl: 'https://x.test/api/v1',
      tokens: tokens,
      httpClient: client,
      onUnauthorized: () => called = true,
    );
    await expectLater(api.send('GET', '/me'), throwsA(isA<ApiException>()));
    expect(called, isTrue);
    expect(await tokens.read(), isNull);
  });

  test('kegagalan jaringan menjadi ApiException status 0', () async {
    final client = MockClient((req) async => throw Exception('putus'));
    final api = ApiClient(baseUrl: 'https://x.test/api/v1', tokens: MemoryTokenStore(), httpClient: client);
    try {
      await api.send('GET', '/services', auth: false);
      fail('harus melempar');
    } on ApiException catch (e) {
      expect(e.isNetwork, isTrue);
    }
  });

  test('login menyimpan token dan pengguna; logout membersihkan', () async {
    final tokens = MemoryTokenStore();
    final client = MockClient((req) async {
      if (req.url.path.endsWith('/auth/login')) {
        expect(req.headers.containsKey('Authorization'), isFalse);
        return http.Response(
            '{"token":"t1","user":{"id":5,"name":"A","email":"a@x.test","role":"patient","verification_status":null}}',
            200,
            headers: _json);
      }
      return http.Response('{"message":"ok"}', 200, headers: _json);
    });
    final api = ApiClient(baseUrl: 'https://x.test/api/v1', tokens: tokens, httpClient: client);
    final auth = AuthController(api, tokens);
    await auth.login(email: 'a@x.test', password: 'rahasia-uji-123');
    expect(auth.status, AuthStatus.signedIn);
    expect(auth.user?.role, 'patient');
    expect(await tokens.read(), 't1');
    await auth.logout();
    expect(auth.status, AuthStatus.signedOut);
    expect(await tokens.read(), isNull);
  });

  test('format rupiah dan waktu WIB', () {
    expect(formatRupiah(100000), 'Rp100.000');
    expect(formatRupiah(950), 'Rp950');
    expect(formatWib(DateTime.utc(2026, 10, 28, 3, 0)), '28/10/2026 10:00 WIB');
  });

  test('model pesanan dan label status', () {
    final b = BookingItem.fromJson({
      'id': 'x', 'code': 'TM-1', 'status': 'CONFIRMED',
      'scheduled_start': '2026-11-05T03:00:00+00:00', 'price_amount': 100000,
      'service': 'Layanan', 'area': 'Wilayah',
    });
    expect(b.priceAmount, 100000);
    expect(b.addressLine, isNull);
    expect(bookingStatusInfo('CONFIRMED').label, 'Dikonfirmasi');
    expect(cancellableStatuses.contains('COMPLETED'), isFalse);
  });

  test('unggah berkas memakai multipart dengan token dan kolom type', () async {
    final tokens = MemoryTokenStore();
    await tokens.write('tok');
    late http.BaseRequest seen;
    late String body;
    final client = MockClient((req) async {
      seen = req;
      body = req.body;
      return http.Response('{"data":{"type":"SIP"}}', 201, headers: _json);
    });
    final api = ApiClient(baseUrl: 'https://x.test/api/v1', tokens: tokens, httpClient: client);
    await PartnerApi(api).uploadDocument(type: 'SIP', bytes: [1, 2, 3], filename: 'sip.pdf');
    expect(seen.method, 'POST');
    expect(seen.url.path, '/api/v1/midwife/documents');
    expect(seen.headers['Authorization'], 'Bearer tok');
    expect(seen.headers['content-type'], startsWith('multipart/form-data'));
    expect(body, contains('name="type"'));
    expect(body, contains('SIP'));
    expect(body, contains('filename="sip.pdf"'));
  });

  test('422 INCOMPLETE_PROFILE membawa daftar kekurangan', () async {
    final client = MockClient((req) async => http.Response(
        '{"code":"INCOMPLETE_PROFILE","message":"Data atau dokumen belum lengkap.","missing":["nik","document:STR"]}',
        422,
        headers: _json));
    final api = ApiClient(baseUrl: 'https://x.test/api/v1', tokens: MemoryTokenStore(), httpClient: client);
    try {
      await PartnerApi(api).submitVerification();
      fail('harus melempar');
    } on ApiException catch (e) {
      expect(e.code, 'INCOMPLETE_PROFILE');
      expect(e.missing, ['nik', 'document:STR']);
    }
  });

  test('model profil mitra: NIK samaran, kelengkapan, dan status terkunci', () {
    final p = PartnerProfileData.fromJson({
      'verification_status': 'NEEDS_CORRECTION',
      'nik': '************3456',
      'sip_number': 'SIP-1',
      'sip_issuer': 'Dinkes',
      'sip_expires_on': '2027-12-31',
      'practice_area': 'Lima Puluh',
      'review_reason': 'Foto buram',
      'documents': [
        {'type': 'SIP', 'mime': 'application/pdf', 'size_bytes': 1000},
        {'type': 'STR', 'mime': 'image/png', 'size_bytes': 2000},
      ],
    });
    expect(p.editable, isTrue);
    expect(p.hasProfessionalData, isTrue);
    expect(p.missingDocuments, ['IDENTITY', 'FACE_PHOTO']);
    expect(p.readyToSubmit, isFalse);
    expect(p.reviewReason, 'Foto buram');
    final locked = PartnerProfileData.fromJson({'verification_status': 'IN_REVIEW'});
    expect(locked.editable, isFalse);
    expect(partnerStatusLabel('ACTIVE'), 'Aktif');
    expect(partnerStatusLabel(null), 'Belum diverifikasi');
  });

  test('penawaran mitra: urai dan susun badan permintaan', () {
    final o = PartnerOfferings.fromJson({
      'accepting_requests': true,
      'service_ids': ['B', 'A'],
      'area_ids': ['Z'],
      'availability': [
        {'weekday': 0, 'hours': [10, 8]},
        {'weekday': 3, 'hours': [16]},
      ],
      'service_point': {'lat': 3.2, 'lng': 99.5, 'radius_km': 15},
    });
    expect(o.totalSlots, 3);
    expect(o.servicePoint?.radiusKm, 15);
    final json = o.copyWith(availability: {
      ...o.availability,
      5: <int>{}, // hari kosong tidak boleh terkirim
    }).toJson();
    expect(json['service_ids'], ['A', 'B']);
    expect(json['availability'], [
      {'weekday': 0, 'hours': [8, 10]},
      {'weekday': 3, 'hours': [16]},
    ]);
    expect(json['service_point'], {'lat': 3.2, 'lng': 99.5, 'radius_km': 15});
    expect(const PartnerOfferings().toJson()['service_point'], isNull);
    expect(partnerWeekdays.first.name, 'Senin');
    expect(partnerWeekdays.first.weekday, 1);
    expect(partnerWeekdays.last.weekday, 0);
  });
}
