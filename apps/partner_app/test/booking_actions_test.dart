import 'package:flutter_test/flutter_test.dart';
import 'package:taranmidwife_mitra/booking_actions.dart';

void main() {
  test('aksi sesuai status pesanan', () {
    expect(actionsFor('OFFERED'), [PartnerAction.accept, PartnerAction.decline]);
    expect(actionsFor('CONFIRMED'), [PartnerAction.start]);
    expect(actionsFor('IN_PROGRESS'), [PartnerAction.complete]);
    expect(actionsFor('COMPLETED'), isEmpty);
    expect(actionsFor('REQUESTED'), isEmpty);
  });

  test('hanya akun aktif boleh menerima, mulai, dan selesai', () {
    expect(isPartnerActive('ACTIVE'), isTrue);
    expect(isPartnerActive('active'), isTrue);
    expect(isPartnerActive('IN_REVIEW'), isFalse);
    expect(isPartnerActive(null), isFalse);
    expect(actionNeedsActive(PartnerAction.decline), isFalse);
    expect(actionNeedsActive(PartnerAction.accept), isTrue);
  });

  test('path aksi sesuai rute API', () {
    expect(actionPath(PartnerAction.accept), 'accept');
    expect(actionPath(PartnerAction.complete), 'complete');
  });
}
