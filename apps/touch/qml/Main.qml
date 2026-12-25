import QtQuick 2.12
import QtWebEngine 1.10
import Lomiri.Components 1.3
import Lomiri.Content 1.3

// The frame around the app's page: the system's own web engine, showing files of this package only. The package has no right to the network.
// What the page asks for in ordinary web ways is answered with the system's own parts: links go to the app that knows them, a saved file and a
// report go through the content picker, and so does a file to open.
MainView {
    id: root
    objectName: "mainView"
    applicationName: "@PACKAGE@"
    width: units.gu(45); height: units.gu(80)
    automaticOrientation: true
    anchorToKeyboard: true
    backgroundColor: theme.name.indexOf("Dark") >= 0 ? "#1A0F0C" : "#FBF3E4"

    property string cache: "/home/phablet/.cache/@PACKAGE@/"
    property var hold: []                                   // items on their way to another app must outlive the call that made them

    WebEngineProfile {
        id: kept
        offTheRecord: false
        storageName: "@PACKAGE@"                            // the charts and settings live in this app's own folder
        persistentCookiesPolicy: WebEngineProfile.NoPersistentCookies
        httpCacheType: WebEngineProfile.NoCache
        httpUserAgent: "Mozilla/5.0 UbuntuTouchApp"
        onDownloadRequested: function (d) { d.path = root.cache + d.downloadFileName; d.accept() }
        onDownloadFinished: function (d) { if (d.state === WebEngineDownloadItem.DownloadCompleted) root.offer(d.path, /\.png$/.test(d.downloadFileName) ? ContentType.Pictures : ContentType.Documents, d.downloadFileName) }
    }
    WebEngineView {
        id: view
        anchors.fill: parent
        profile: kept
        url: Qt.resolvedUrl("../www/index.html")
        zoomFactor: units.gu(1) / 8.4                       // the same measure the system's own web apps use
        backgroundColor: root.backgroundColor
        settings.localContentCanAccessRemoteUrls: false
        settings.localContentCanAccessFileUrls: true
        settings.javascriptCanOpenWindows: true
        settings.javascriptCanAccessClipboard: true
        onContextMenuRequested: function (r) { r.accepted = true }
        onNavigationRequested: function (r) {
            var u = r.url.toString()
            if (u.indexOf("file:") === 0 || u.indexOf("about:") === 0) return
            r.action = WebEngineNavigationRequest.IgnoreRequest
            if (u.indexOf("shashwata:share?") === 0) root.offerText(decodeURIComponent(u.substring(16)))
            else if (u.indexOf("https://wa.me/") === 0 || u.indexOf("tel:") === 0) Qt.openUrlExternally(r.url)
        }
        onNewViewRequested: function (r) { r.openIn(report) }
        onFileDialogRequested: function (r) { r.accepted = true; root.waiting = r; opener.visible = true }
        onRenderProcessTerminated: reload()
        Component.onCompleted: forceActiveFocus()
    }
    // the finished report, laid out where nobody sees it, then written as a PDF
    WebEngineView {
        id: report
        width: 794; height: 1123; x: -5000
        profile: kept
        property string file: root.cache + "report.pdf"
        onLoadingChanged: function (l) { if (l.status === WebEngineView.LoadSucceededStatus) settle.restart() }
        onPdfPrintingFinished: function (path, ok) { if (ok) root.offer(path, ContentType.Documents, "") }
        Timer { id: settle; interval: 700; onTriggered: report.printToPdf(report.file, WebEngineView.A4, WebEngineView.Portrait) }
    }

    property var waiting: null
    property var parcel: null
    property string parcelName: ""
    function offer(path, type, name) { parcelName = name; parcel = item.createObject(root, { "url": "file://" + path }); saver.contentType = type; saver.handler = name.indexOf("share-") === 0 ? ContentHandler.Share : ContentHandler.Destination; saver.visible = true }
    function offerText(text) { parcelName = ""; parcel = item.createObject(root, { "text": text }); saver.contentType = ContentType.Text; saver.handler = ContentHandler.Share; saver.visible = true }
    function told(name) { if (parcelName) view.runJavaScript("window.shashwataSaved(" + JSON.stringify(name) + ")"); parcelName = "" }
    Component { id: item; ContentItem {} }

    ContentPeerPicker {
        id: saver
        anchors.fill: parent; visible: false; showTitle: true
        contentType: ContentType.Documents; handler: ContentHandler.Destination
        onPeerSelected: { var t = peer.request(); t.items = [root.parcel]; t.state = ContentTransfer.Charged; root.hold.push(t); visible = false; root.told(root.parcelName) }
        onCancelPressed: { visible = false; root.told(null) }
    }
    ContentPeerPicker {
        id: opener
        anchors.fill: parent; visible: false; showTitle: true
        contentType: ContentType.All; handler: ContentHandler.Source
        property var transfer: null
        onPeerSelected: { peer.selectionType = ContentTransfer.Single; transfer = peer.request(); visible = false }
        onCancelPressed: { visible = false; if (root.waiting) root.waiting.dialogReject(); root.waiting = null }
    }
    Connections {
        target: opener.transfer
        function onStateChanged() { if (opener.transfer.state === ContentTransfer.Charged && root.waiting) { root.waiting.dialogAccept([opener.transfer.items[0].url.toString().replace("file://", "")]); root.waiting = null } }
    }
}
