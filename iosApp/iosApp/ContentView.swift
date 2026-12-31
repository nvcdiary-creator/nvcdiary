import SwiftUI
import SharedNvc

struct ContentView: View {
    private let todayIso: String = {
        let fmt = DateFormatter()
        fmt.dateFormat = "yyyy-MM-dd"
        fmt.timeZone = TimeZone(identifier: "Asia/Kathmandu")
        return fmt.string(from: Date())
    }()

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    VStack(alignment: .leading, spacing: 6) {
                        Text("राष्ट्रिय सतर्कता केन्द्र")
                            .font(.title2.bold())
                        Text("NVC Diary • दैनिक कार्य डायरी र कार्यबोझ विश्लेषण")
                            .font(.subheadline)
                            .foregroundColor(.secondary)
                        Text("आजको मिति: \(SharedCalendar.shared.formatBsDisplay(adIso: todayIso))")
                            .font(.footnote.weight(.semibold))
                            .foregroundColor(Color(red: 0.39, green: 0.40, blue: 0.95))
                    }
                    .padding()
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(Color.white)
                    .cornerRadius(16)
                    .shadow(color: .black.opacity(0.05), radius: 6, y: 2)

                    Text("संगठनात्मक महाशाखाहरू")
                        .font(.headline)

                    ForEach(0..<SharedOrg.shared.DIVISIONS.count, id: \.self) { idx in
                        let div = SharedOrg.shared.DIVISIONS[idx]
                        VStack(alignment: .leading, spacing: 6) {
                            Text(div.name)
                                .font(.subheadline.bold())
                            Text("\(SharedCalendar.shared.np(value: div.branches.count)) शाखाहरू")
                                .font(.caption)
                                .foregroundColor(.secondary)
                        }
                        .padding()
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(Color.white)
                        .cornerRadius(14)
                    }
                }
                .padding()
            }
            .background(Color(red: 0.97, green: 0.98, blue: 0.99))
            .navigationTitle("NVC Diary")
        }
    }
}
