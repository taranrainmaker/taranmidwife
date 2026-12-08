enum PartnerAction { accept, decline, start, complete }

/// Aksi yang boleh dilakukan mitra pada suatu status pesanan.
List<PartnerAction> actionsFor(String status) {
  switch (status) {
    case 'OFFERED':
      return const [PartnerAction.accept, PartnerAction.decline];
    case 'CONFIRMED':
      return const [PartnerAction.start];
    case 'IN_PROGRESS':
      return const [PartnerAction.complete];
    default:
      return const [];
  }
}

String actionPath(PartnerAction a) => switch (a) {
      PartnerAction.accept => 'accept',
      PartnerAction.decline => 'decline',
      PartnerAction.start => 'start',
      PartnerAction.complete => 'complete',
    };

String actionLabel(PartnerAction a) => switch (a) {
      PartnerAction.accept => 'Terima tugas',
      PartnerAction.decline => 'Tolak',
      PartnerAction.start => 'Mulai kunjungan',
      PartnerAction.complete => 'Selesaikan kunjungan',
    };

/// Terima, mulai, dan selesai hanya boleh jika akun mitra berstatus aktif.
bool actionNeedsActive(PartnerAction a) => a != PartnerAction.decline;

bool isPartnerActive(String? verificationStatus) =>
    (verificationStatus ?? '').toUpperCase() == 'ACTIVE';
