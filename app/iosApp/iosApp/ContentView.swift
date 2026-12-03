import UIKit
import SwiftUI
import Shared

struct ComposeView: UIViewControllerRepresentable {
    let allianceQuery: String

    func makeUIViewController(context: Self.Context) -> UIViewController {
        let serverURL = Bundle.main.object(forInfoDictionaryKey: "FiveLinksServerURL") as? String ?? ""
        let shareURL = Bundle.main.object(forInfoDictionaryKey: "FiveLinksShareWebURL") as? String ?? ""
        #if DEBUG
        let requiresSecureOnline = false
        #else
        let requiresSecureOnline = true
        #endif
        return MainViewControllerKt.MainViewController(
            onlineServerUrl: serverURL,
            requireSecureOnline: requiresSecureOnline,
            allianceShareWebUrl: shareURL,
            allianceQuery: allianceQuery
        )
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {}
}

struct ContentView: View {
    @State private var allianceQuery = ""

    var body: some View {
        ComposeView(allianceQuery: allianceQuery)
            .id(allianceQuery)
            .ignoresSafeArea()
            .onOpenURL { url in
                guard url.scheme == "fivelinks", url.host == "open", let query = url.query else { return }
                allianceQuery = query
            }
    }
}
