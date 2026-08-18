import 'dart:convert';
import 'package:web_socket_channel/web_socket_channel.dart';

class PreviewMessage {
  final String type;
  final String? requestId;
  final String? widgetId;
  final Map<String, dynamic>? variant;
  final Map<String, dynamic>? matrixConfig;
  final Map<String, dynamic>? accessibilityConfig;
  final String? status;
  final String? errorCode;
  final String? message;
  final String? sourceLocation;
  final List<String>? fixes;

  PreviewMessage({
    required this.type,
    this.requestId,
    this.widgetId,
    this.variant,
    this.matrixConfig,
    this.accessibilityConfig,
    this.status,
    this.errorCode,
    this.message,
    this.sourceLocation,
    this.fixes,
  });

  factory PreviewMessage.fromJson(Map<String, dynamic> json) {
    return PreviewMessage(
      type: json['type'] as String,
      requestId: json['requestId'] as String?,
      widgetId: json['widgetId'] as String?,
      variant: json['variant'] as Map<String, dynamic>?,
      matrixConfig: json['matrixConfig'] as Map<String, dynamic>?,
      accessibilityConfig: json['accessibilityConfig'] as Map<String, dynamic>?,
      status: json['status'] as String?,
      errorCode: json['errorCode'] as String?,
      message: json['message'] as String?,
      sourceLocation: json['sourceLocation'] as String?,
      fixes: (json['fixes'] as List<dynamic>?)?.cast<String>(),
    );
  }
}

class PreviewResponse {
  final String type;
  final String? requestId;
  final String? status;
  final String? errorCode;
  final String? message;
  final List<String>? fixes;
  final Map<String, dynamic>? widgetTree;
  final List<Map<String, dynamic>>? diagnostics;

  PreviewResponse({
    required this.type,
    this.requestId,
    this.status,
    this.errorCode,
    this.message,
    this.fixes,
    this.widgetTree,
    this.diagnostics,
  });

  Map<String, dynamic> toJson() {
    return {
      'type': type,
      if (requestId != null) 'requestId': requestId,
      if (status != null) 'status': status,
      if (errorCode != null) 'errorCode': errorCode,
      if (message != null) 'message': message,
      if (fixes != null) 'fixes': fixes,
      if (widgetTree != null) 'widgetTree': widgetTree,
      if (diagnostics != null) 'diagnostics': diagnostics,
    };
  }
}

class PreviewBridge {
  WebSocketChannel? _channel;
  bool _connected = false;

  final List<void Function(PreviewMessage)> _listeners = [];

  bool get isConnected => _connected;

  void setChannel(WebSocketChannel channel) {
    _channel = channel;
    _connected = true;
    _channel!.stream.listen(
      (data) {
        try {
          final json = jsonDecode(data as String) as Map<String, dynamic>;
          final message = PreviewMessage.fromJson(json);
          for (final listener in _listeners) {
            listener(message);
          }
        } catch (e) {
          // Ignore malformed messages
        }
      },
      onDone: () {
        _connected = false;
      },
      onError: (error) {
        _connected = false;
      },
    );
    send(PreviewResponse(type: 'ready', status: 'ok'));
  }

  void addListener(void Function(PreviewMessage) listener) {
    _listeners.add(listener);
  }

  void removeListener(void Function(PreviewMessage) listener) {
    _listeners.remove(listener);
  }

  void send(PreviewResponse response) {
    if (_channel != null && _connected) {
      _channel!.sink.add(jsonEncode(response.toJson()));
    }
  }

  void disconnect() {
    _channel?.sink.close();
    _connected = false;
  }
}
