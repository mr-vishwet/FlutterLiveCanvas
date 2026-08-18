import 'package:flutter/material.dart';

class MatrixPreviewHost extends StatefulWidget {
  final List<MatrixTileConfig> tiles;
  final int columns;

  const MatrixPreviewHost({
    super.key,
    required this.tiles,
    this.columns = 2,
  });

  @override
  State<MatrixPreviewHost> createState() => _MatrixPreviewHostState();
}

class _MatrixPreviewHostState extends State<MatrixPreviewHost> {
  @override
  Widget build(BuildContext context) {
    final rows = (widget.tiles.length / widget.columns).ceil();

    return GridView.builder(
      gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
        crossAxisCount: widget.columns,
        childAspectRatio: 0.8,
        mainAxisSpacing: 4.0,
        crossAxisSpacing: 4.0,
      ),
      itemCount: widget.tiles.length,
      itemBuilder: (context, index) {
        return _MatrixTileWidget(
          config: widget.tiles[index],
          index: index,
        );
      },
    );
  }
}

class MatrixTileConfig {
  final String devicePreset;
  final String themeMode;
  final String locale;
  final double textScale;
  final String statePreset;
  final String label;
  final Size viewportSize;
  final double devicePixelRatio;

  const MatrixTileConfig({
    this.devicePreset = 'pixel_8',
    this.themeMode = 'light',
    this.locale = 'en',
    this.textScale = 1.0,
    this.statePreset = 'default',
    this.label = '',
    this.viewportSize = const Size(412, 915),
    this.devicePixelRatio = 2.625,
  });
}

class _MatrixTileWidget extends StatelessWidget {
  final MatrixTileConfig config;
  final int index;

  const _MatrixTileWidget({
    required this.config,
    required this.index,
  });

  @override
  Widget build(BuildContext context) {
    return Card(
      clipBehavior: Clip.antiAlias,
      child: Column(
        children: [
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
            color: Colors.grey.shade900,
            child: Row(
              children: [
                Text(
                  config.label.isNotEmpty ? config.label : 'Tile ${index + 1}',
                  style: const TextStyle(
                    color: Colors.white70,
                    fontSize: 10,
                  ),
                ),
                const Spacer(),
                Text(
                  '${config.devicePreset} | ${config.themeMode}',
                  style: const TextStyle(
                    color: Colors.white38,
                    fontSize: 9,
                  ),
                ),
              ],
            ),
          ),
          Expanded(
            child: Container(
              color: Colors.grey.shade100,
              width: config.viewportSize.width / 4,
              child: Center(
                child: Text(
                  'Preview\n${config.devicePreset}',
                  textAlign: TextAlign.center,
                  style: const TextStyle(
                    color: Colors.grey,
                    fontSize: 12,
                  ),
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}
