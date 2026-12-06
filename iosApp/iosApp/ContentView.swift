import SwiftUI
import UIKit
import BackbenchUi

/// Hosts the shared Compose Multiplatform student app. All UI and logic live in Kotlin.
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.mainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea(.all)
            .background(Color(red: 0x14 / 255, green: 0x17 / 255, blue: 0x1C / 255))
    }
}
