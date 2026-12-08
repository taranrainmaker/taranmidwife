/// Jam mulai kunjungan yang diterima server (`BookingController::SLOT_HOURS`).
const partnerSlotHours = <int>[8, 10, 12, 14, 16];

/// Jenis dokumen mitra (`MidwifeProfileController::DOC_TYPES`), berurutan.
const partnerDocumentTypes = <String>['SIP', 'STR', 'IDENTITY', 'FACE_PHOTO'];

/// Status profil yang masih boleh diubah mitra (selain itu server menjawab 409 PROFILE_LOCKED).
const partnerEditableStatuses = <String>{'DRAFT', 'NEEDS_CORRECTION', 'EXPIRED'};

String partnerDocumentLabel(String type) => switch (type) {
      'SIP' => 'Surat Izin Praktik (SIP)',
      'STR' => 'Surat Tanda Registrasi (STR)',
      'IDENTITY' => 'KTP / identitas',
      'FACE_PHOTO' => 'Foto wajah',
      _ => type,
    };

/// Foto wajah hanya boleh gambar; dokumen lain boleh gambar atau PDF.
List<String> partnerDocumentExtensions(String type) =>
    type == 'FACE_PHOTO' ? const ['jpg', 'jpeg', 'png'] : const ['jpg', 'jpeg', 'png', 'pdf'];

/// Batas ukuran berkas di server: 5 MB.
const partnerDocumentMaxBytes = 5 * 1024 * 1024;

String partnerStatusLabel(String? status) => switch ((status ?? '').toUpperCase()) {
      'DRAFT' => 'Belum diajukan',
      'SUBMITTED' => 'Menunggu tinjauan',
      'IN_REVIEW' => 'Sedang ditinjau',
      'NEEDS_CORRECTION' => 'Perlu perbaikan',
      'APPROVED' => 'Disetujui, menunggu aktivasi',
      'ACTIVE' => 'Aktif',
      'REJECTED' => 'Ditolak',
      'SUSPENDED' => 'Ditangguhkan',
      'EXPIRED' => 'SIP kedaluwarsa',
      '' => 'Belum diverifikasi',
      final other => other,
    };

class PartnerDocumentInfo {
  const PartnerDocumentInfo({required this.type, this.mime, this.sizeBytes});

  factory PartnerDocumentInfo.fromJson(Map<String, dynamic> j) => PartnerDocumentInfo(
        type: '${j['type'] ?? ''}',
        mime: j['mime'] as String?,
        sizeBytes: (j['size_bytes'] as num?)?.toInt(),
      );

  final String type;
  final String? mime;
  final int? sizeBytes;
}

class PartnerProfileData {
  const PartnerProfileData({
    required this.verificationStatus,
    this.nikMasked,
    this.sipNumber,
    this.sipIssuer,
    this.sipExpiresOn,
    this.practiceArea,
    this.reviewReason,
    this.documents = const [],
  });

  factory PartnerProfileData.fromJson(Map<String, dynamic> j) => PartnerProfileData(
        verificationStatus: '${j['verification_status'] ?? 'DRAFT'}',
        nikMasked: j['nik'] as String?,
        sipNumber: j['sip_number'] as String?,
        sipIssuer: j['sip_issuer'] as String?,
        sipExpiresOn: j['sip_expires_on'] as String?,
        practiceArea: j['practice_area'] as String?,
        reviewReason: j['review_reason'] as String?,
        documents: (j['documents'] as List? ?? const [])
            .map((e) => PartnerDocumentInfo.fromJson(e as Map<String, dynamic>))
            .toList(),
      );

  final String verificationStatus;

  /// NIK selalu dimasking server (hanya 4 digit terakhir); tidak bisa diisi ulang ke formulir.
  final String? nikMasked;
  final String? sipNumber;
  final String? sipIssuer;

  /// Format `yyyy-MM-dd`.
  final String? sipExpiresOn;
  final String? practiceArea;
  final String? reviewReason;
  final List<PartnerDocumentInfo> documents;

  bool get editable => partnerEditableStatuses.contains(verificationStatus.toUpperCase());

  Set<String> get uploadedTypes => {for (final d in documents) d.type};

  bool get hasProfessionalData =>
      _filled(nikMasked) &&
      _filled(sipNumber) &&
      _filled(sipIssuer) &&
      _filled(sipExpiresOn) &&
      _filled(practiceArea);

  List<String> get missingDocuments =>
      [for (final t in partnerDocumentTypes) if (!uploadedTypes.contains(t)) t];

  bool get readyToSubmit => hasProfessionalData && missingDocuments.isEmpty;

  static bool _filled(String? v) => v != null && v.trim().isNotEmpty;
}

class ServicePoint {
  const ServicePoint({required this.lat, required this.lng, required this.radiusKm});

  factory ServicePoint.fromJson(Map<String, dynamic> j) => ServicePoint(
        lat: (j['lat'] as num).toDouble(),
        lng: (j['lng'] as num).toDouble(),
        radiusKm: (j['radius_km'] as num).toInt(),
      );

  final double lat;
  final double lng;
  final int radiusKm;

  Map<String, Object> toJson() => {'lat': lat, 'lng': lng, 'radius_km': radiusKm};
}

class PartnerOfferings {
  const PartnerOfferings({
    this.acceptingRequests = false,
    this.serviceIds = const {},
    this.areaIds = const {},
    this.availability = const {},
    this.servicePoint,
  });

  factory PartnerOfferings.fromJson(Map<String, dynamic> j) {
    final avail = <int, Set<int>>{};
    for (final d in (j['availability'] as List? ?? const [])) {
      final m = d as Map<String, dynamic>;
      avail[(m['weekday'] as num).toInt()] = {
        for (final h in (m['hours'] as List? ?? const [])) (h as num).toInt(),
      };
    }
    final sp = j['service_point'];
    return PartnerOfferings(
      acceptingRequests: j['accepting_requests'] == true,
      serviceIds: {for (final e in (j['service_ids'] as List? ?? const [])) '$e'},
      areaIds: {for (final e in (j['area_ids'] as List? ?? const [])) '$e'},
      availability: avail,
      servicePoint: sp is Map<String, dynamic> ? ServicePoint.fromJson(sp) : null,
    );
  }

  final bool acceptingRequests;
  final Set<String> serviceIds;
  final Set<String> areaIds;

  /// Hari (0 = Minggu … 6 = Sabtu, sesuai server) → jam mulai yang tersedia.
  final Map<int, Set<int>> availability;
  final ServicePoint? servicePoint;

  int get totalSlots => availability.values.fold(0, (a, s) => a + s.length);

  bool get hasServices => serviceIds.isNotEmpty;
  bool get hasAreas => areaIds.isNotEmpty;
  bool get hasSchedule => totalSlots > 0;
  bool get hasServicePoint => servicePoint != null;

  /// Badan permintaan `PUT /midwife/offerings`. Hari tanpa jam tidak dikirim
  /// karena server mewajibkan minimal satu jam per hari.
  Map<String, Object?> toJson() {
    final days = availability.keys.toList()..sort();
    return {
      'service_ids': serviceIds.toList()..sort(),
      'area_ids': areaIds.toList()..sort(),
      'availability': [
        for (final d in days)
          if (availability[d]!.isNotEmpty)
            {'weekday': d, 'hours': availability[d]!.toList()..sort()},
      ],
      'accepting_requests': acceptingRequests,
      'service_point': servicePoint?.toJson(),
    };
  }

  PartnerOfferings copyWith({
    bool? acceptingRequests,
    Set<String>? serviceIds,
    Set<String>? areaIds,
    Map<int, Set<int>>? availability,
    ServicePoint? servicePoint,
    bool clearServicePoint = false,
  }) =>
      PartnerOfferings(
        acceptingRequests: acceptingRequests ?? this.acceptingRequests,
        serviceIds: serviceIds ?? this.serviceIds,
        areaIds: areaIds ?? this.areaIds,
        availability: availability ?? this.availability,
        servicePoint: clearServicePoint ? null : (servicePoint ?? this.servicePoint),
      );
}

/// Hari pada jadwal, urut tampil Senin–Minggu. Nilai `weekday` mengikuti server
/// (`extract(dow)` PostgreSQL): 0 = Minggu, 1 = Senin, … 6 = Sabtu.
const partnerWeekdays = <({int weekday, String name})>[
  (weekday: 1, name: 'Senin'),
  (weekday: 2, name: 'Selasa'),
  (weekday: 3, name: 'Rabu'),
  (weekday: 4, name: 'Kamis'),
  (weekday: 5, name: 'Jumat'),
  (weekday: 6, name: 'Sabtu'),
  (weekday: 0, name: 'Minggu'),
];
