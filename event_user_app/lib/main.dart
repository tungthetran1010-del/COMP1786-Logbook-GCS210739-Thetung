import 'dart:convert';
import 'package:flutter/material.dart';
import 'package:http/http.dart' as http;

void main() {
  runApp(const MaterialApp(
    debugShowCheckedModeBanner: false,
    home: EventUserScreen(),
  ));
}

class EventUserScreen extends StatefulWidget {
  const EventUserScreen({super.key});

  @override
  State<EventUserScreen> createState() => _EventUserScreenState();
}

class _EventUserScreenState extends State<EventUserScreen> {
  final String apiUrl = "https://6afb26b6730c1d152f3334e9.mockapi.io/events";
  List<dynamic> events = [];
  bool isLoading = true;

  @override
  void initState() {
    super.initState();
    fetchEvents();
  }

  Future<void> fetchEvents() async {
    setState(() => isLoading = true);
    try {
      final response = await http.get(Uri.parse(apiUrl));
      if (response.statusCode == 200) {
        setState(() {
          events = json.decode(utf8.decode(response.bodyBytes));
          isLoading = false;
        });
      } else {
        setState(() => isLoading = false);
      }
    } catch (e) {
      setState(() => isLoading = false);
      debugPrint("Lỗi tải dữ liệu: $e");
    }
  }

  // Mở hộp thoại hiển thị đầy đủ Description, Phone và danh sách Sessions
  void _showEventDetails(Map<String, dynamic> event) {
    final List<dynamic> sessions = event['sessions'] ?? [];
    final String description = (event['description'] ?? '').toString().trim();
    final String phone = (event['phone'] ?? '').toString().trim();

    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(16)),
      ),
      builder: (context) => DraggableScrollableSheet(
        expand: false,
        initialChildSize: 0.6,
        maxChildSize: 0.9,
        builder: (context, scrollController) => Padding(
          padding: const EdgeInsets.all(16),
          child: ListView(
            controller: scrollController,
            children: [
              Text(
                event['name'] ?? 'Không có tên',
                style: const TextStyle(fontSize: 22, fontWeight: FontWeight.bold),
              ),
              const SizedBox(height: 8),
              Text("📅 Ngày: ${event['date'] ?? 'N/A'}"),
              Text("📍 Địa điểm: ${event['location'] ?? 'N/A'}"),
              Text("✉️ Email: ${event['email'] ?? 'N/A'}"),
              if (phone.isNotEmpty) Text("📞 Điện thoại: $phone"),
              if (description.isNotEmpty) ...[
                const SizedBox(height: 8),
                Text("📝 Mô tả: $description"),
              ],
              const Divider(height: 24),
              Text(
                "Danh sách Sessions (${sessions.length})",
                style: const TextStyle(fontSize: 17, fontWeight: FontWeight.bold),
              ),
              const SizedBox(height: 8),
              if (sessions.isEmpty)
                const Text("Sự kiện này chưa có session nào.",
                    style: TextStyle(color: Colors.grey))
              else
                ...sessions.map((s) => Card(
                  color: Colors.blue.shade50,
                  margin: const EdgeInsets.only(bottom: 8),
                  child: Padding(
                    padding: const EdgeInsets.all(12),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          "${s['name'] ?? ''} (${s['type'] ?? 'Session'})",
                          style: const TextStyle(
                              fontWeight: FontWeight.bold, fontSize: 15),
                        ),
                        const SizedBox(height: 4),
                        Text("⏰ Thời gian: ${s['time'] ?? ''}"),
                        Text("🚪 Phòng: ${s['room'] ?? ''}"),
                        if ((s['speaker'] ?? '').toString().isNotEmpty)
                          Text("🎤 Diễn giả: ${s['speaker']}"),
                        if ((s['description'] ?? '').toString().isNotEmpty)
                          Text("ℹ️ Chi tiết: ${s['description']}"),
                      ],
                    ),
                  ),
                )),
            ],
          ),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text("Danh Sách Sự Kiện"),
        actions: [
          IconButton(
            icon: const Icon(Icons.refresh),
            onPressed: fetchEvents,
          )
        ],
      ),
      body: isLoading
          ? const Center(child: CircularProgressIndicator())
          : events.isEmpty
          ? const Center(child: Text("Chưa có sự kiện nào trên Cloud"))
          : ListView.builder(
        itemCount: events.length,
        itemBuilder: (context, index) {
          final item = events[index];
          final List<dynamic> sessions = item['sessions'] ?? [];

          return Card(
            margin: const EdgeInsets.symmetric(
                horizontal: 12, vertical: 6),
            child: ListTile(
              leading: const Icon(Icons.event, color: Colors.blue),
              title: Text(
                item['name'] ?? 'Không có tên',
                style: const TextStyle(fontWeight: FontWeight.bold),
              ),
              subtitle: Text(
                "Ngày: ${item['date'] ?? ''} | Tại: ${item['location'] ?? ''}\n"
                    "Số buổi (Sessions): ${sessions.length} • Bấm để xem chi tiết",
              ),
              isThreeLine: true,
              trailing: const Icon(Icons.chevron_right),
              onTap: () => _showEventDetails(item),
            ),
          );
        },
      ),
    );
  }
}