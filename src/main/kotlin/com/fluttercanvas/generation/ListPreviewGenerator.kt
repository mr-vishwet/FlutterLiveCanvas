package com.fluttercanvas.generation

import com.fluttercanvas.preview.ListWidgetInfo
import com.fluttercanvas.preview.ListWidgetType
import com.fluttercanvas.preview.DataMimicConfig

class ListPreviewGenerator {

    private val dataMimicEngine = DataMimicEngine

    fun generateListViewCode(
        info: ListWidgetInfo,
        config: DataMimicConfig,
        index: Int = 0,
    ): String {
        val count = config.itemCount
        val hasMimicData = config.enabled

        return if (info.itemWidgetName != null && hasMimicData) {
            generateSmartListView(info, count)
        } else if (hasMimicData) {
            generateGenericListView(info, count)
        } else {
            generateMinimalListView(info, count)
        }
    }

    fun generateGridViewCode(
        info: ListWidgetInfo,
        config: DataMimicConfig,
        index: Int = 0,
    ): String {
        val count = config.itemCount
        val crossAxisCount = info.crossAxisCount ?: 2
        val hasMimicData = config.enabled

        return if (info.itemWidgetName != null && hasMimicData) {
            generateSmartGridView(info, count, crossAxisCount)
        } else if (hasMimicData) {
            generateGenericGridView(info, count, crossAxisCount)
        } else {
            generateMinimalGridView(info, count, crossAxisCount)
        }
    }

    fun generateAllListPreviews(
        listWidgets: List<ListWidgetInfo>,
        config: DataMimicConfig,
    ): String {
        if (listWidgets.isEmpty()) return ""

        val previewBuilders = listWidgets.mapIndexed { i, info ->
            when (info.type) {
                ListWidgetType.ListView -> "\n    // ListView preview: ${info.variableName ?: "list_$i"}\n    ${generateListViewCode(info, config, i)}"
                ListWidgetType.GridView -> "\n    // GridView preview: ${info.variableName ?: "grid_$i"}\n    ${generateGridViewCode(info, config, i)}"
            }
        }

        return previewBuilders.joinToString("\n")
    }

    fun generateMimicDataList(info: ListWidgetInfo, config: DataMimicConfig): String {
        val count = config.itemCount
        val itemName = info.itemWidgetName ?: "ListItem"

        return if (config.enabled) {
            val items = (0 until count).joinToString(",\n    ") { i ->
                dataMimicEngine.generateItemInstance(itemName, listOf(
                    "title" to "String",
                    "subtitle" to "String",
                    "icon" to "IconData",
                ), i)
            }
            "[\n    $items,\n  ]"
        } else {
            "List.generate($count, (i) => ${itemName}(\n      title: 'Item \${i + 1}',\n    ))"
        }
    }

    private fun generateSmartListView(info: ListWidgetInfo, count: Int): String {
        val itemName = info.itemWidgetName ?: "ListItem"
        return """
ListView.builder(
  itemCount: $count,
  itemBuilder: (context, index) {
    return $itemName(
      title: 'Item ${'$'}{index + 1}',
      subtitle: 'Description for item ${'$'}{index + 1}',
    );
  },
)
""".trimIndent()
    }

    private fun generateGenericListView(info: ListWidgetInfo, count: Int): String {
        val colors = listOf("Colors.blue.shade100", "Colors.green.shade100", "Colors.orange.shade100",
            "Colors.purple.shade100", "Colors.teal.shade100")
        val icons = listOf("Icons.star", "Icons.favorite", "Icons.work", "Icons.school", "Icons.home")

        val items = (0 until count).joinToString(",\n      ") { i ->
            val color = colors[i % colors.size]
            val icon = icons[i % icons.size]
            val name = listOf("Alice", "Bob", "Charlie", "Diana", "Eve", "Frank", "Grace", "Hank", "Ivy", "Jack")[i % 10]
            val title = listOf("Welcome", "Meeting", "Reminder", "Task", "Note", "Alert", "Message", "Event", "Update", "Digest")[i % 10]
            "ListItem(\n        leading: CircleAvatar(backgroundColor: $color, child: Icon($icon)),\n        title: Text('$title'),\n        subtitle: Text('$name - sample description'),\n      )"
        }

        return """
ListView.builder(
  itemCount: $count,
  itemBuilder: (context, index) {
    final items = <Widget>[
      $items
    ];
    return items[index % items.length];
  },
)
""".trimIndent()
    }

    private fun generateMinimalListView(info: ListWidgetInfo, count: Int): String {
        return """
ListView.builder(
  itemCount: $count,
  itemBuilder: (context, index) {
    return ListTile(
      title: Text('Item ${'$'}{index + 1}'),
    );
  },
)
""".trimIndent()
    }

    private fun generateSmartGridView(info: ListWidgetInfo, count: Int, crossAxisCount: Int): String {
        val itemName = info.itemWidgetName ?: "GridItem"
        return """
GridView.builder(
  gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
    crossAxisCount: $crossAxisCount,
    childAspectRatio: 1.0,
    mainAxisSpacing: 8.0,
    crossAxisSpacing: 8.0,
  ),
  itemCount: $count,
  itemBuilder: (context, index) {
    return $itemName(
      title: 'Grid ${'$'}{index + 1}',
    );
  },
)
""".trimIndent()
    }

    private fun generateGenericGridView(info: ListWidgetInfo, count: Int, crossAxisCount: Int): String {
        return """
GridView.builder(
  gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
    crossAxisCount: $crossAxisCount,
    childAspectRatio: 1.0,
    mainAxisSpacing: 8.0,
    crossAxisSpacing: 8.0,
  ),
  itemCount: $count,
  itemBuilder: (context, index) {
    return Card(
      child: Center(
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            Icon(Icons.image, size: 32, color: Colors.grey),
            const SizedBox(height: 4),
            Text('Item ${'$'}{index + 1}', style: const TextStyle(fontSize: 12)),
          ],
        ),
      ),
    );
  },
)
""".trimIndent()
    }

    private fun generateMinimalGridView(info: ListWidgetInfo, count: Int, crossAxisCount: Int): String {
        return """
GridView.builder(
  gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
    crossAxisCount: $crossAxisCount,
    childAspectRatio: 1.0,
  ),
  itemCount: $count,
  itemBuilder: (context, index) {
    return Container(
      color: Colors.grey.shade200,
      child: Center(child: Text('${'$'}{index + 1}')),
    );
  },
)
""".trimIndent()
    }
}
