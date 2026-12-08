import 'dart:convert';

import 'package:http/http.dart' as http;

import 'api_exception.dart';
import 'token_store.dart';

typedef JsonMap = Map<String, dynamic>;

class ApiClient {
  ApiClient({
    required this.baseUrl,
    required this.tokens,
    http.Client? httpClient,
    this.onUnauthorized,
  }) : _http = httpClient ?? http.Client();

  final String baseUrl;
  final TokenStore tokens;
  final http.Client _http;
  void Function()? onUnauthorized;

  Uri _uri(String path, Map<String, String>? query) {
    final base = baseUrl.endsWith('/') ? baseUrl.substring(0, baseUrl.length - 1) : baseUrl;
    final uri = Uri.parse('$base$path');
    return (query == null || query.isEmpty) ? uri : uri.replace(queryParameters: query);
  }

  Future<JsonMap> send(
    String method,
    String path, {
    Map<String, String>? query,
    Object? body,
    Map<String, String>? headers,
    bool auth = true,
  }) async {
    final h = <String, String>{'Accept': 'application/json'};
    if (body != null) h['Content-Type'] = 'application/json';
    if (headers != null) h.addAll(headers);
    if (auth) await _addToken(h);
    final request = http.Request(method, _uri(path, query));
    request.headers.addAll(h);
    if (body != null) request.body = jsonEncode(body);
    return _execute(request, auth: auth, timeout: const Duration(seconds: 20));
  }

  /// Mengunggah satu berkas (multipart/form-data) dengan token pengguna.
  /// Batas waktu lebih panjang karena berkas bisa sampai beberapa MB.
  Future<JsonMap> upload(
    String path, {
    required String fileField,
    required List<int> bytes,
    required String filename,
    Map<String, String> fields = const {},
  }) async {
    final request = http.MultipartRequest('POST', _uri(path, null));
    request.headers['Accept'] = 'application/json';
    await _addToken(request.headers);
    request.fields.addAll(fields);
    request.files.add(http.MultipartFile.fromBytes(fileField, bytes, filename: filename));
    return _execute(request, auth: true, timeout: const Duration(seconds: 90));
  }

  Future<void> _addToken(Map<String, String> headers) async {
    final token = await tokens.read();
    if (token != null && token.isNotEmpty) headers['Authorization'] = 'Bearer $token';
  }

  Future<JsonMap> _execute(
    http.BaseRequest request, {
    required bool auth,
    required Duration timeout,
  }) async {
    final http.Response res;
    try {
      final streamed = await _http.send(request).timeout(timeout);
      res = await http.Response.fromStream(streamed);
    } catch (_) {
      throw const ApiException(
        status: 0,
        message: 'Tidak dapat terhubung. Periksa koneksi internet Anda lalu coba lagi.',
      );
    }

    JsonMap data = {};
    if (res.bodyBytes.isNotEmpty) {
      try {
        final decoded = jsonDecode(utf8.decode(res.bodyBytes));
        if (decoded is Map<String, dynamic>) data = decoded;
      } catch (_) {}
    }
    if (res.statusCode >= 200 && res.statusCode < 300) return data;
    if (res.statusCode == 401 && auth) {
      await tokens.clear();
      onUnauthorized?.call();
    }
    throw ApiException.fromResponse(res.statusCode, data);
  }
}
