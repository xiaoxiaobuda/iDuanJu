import XCTest

/// Regression for #175: opening and dismissing `MusicNowPlayingView` via the bottom music
/// capsule must not collapse the top safe-area insets on iOS 26+ `TabView`.
final class MusicCapsuleSafeAreaUITests: XCTestCase {
    func testDismissingMusicCapsulePreservesTopSafeAreaAcrossTabs() {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchEnvironment = ["STV_SEED_MUSIC": "1", "STV_HERO_STILL": "1"]
        app.launch()

        let el: (String) -> XCUIElement = { app.descendants(matching: .any)[$0].firstMatch }
        let search = el("home.search")
        XCTAssertTrue(search.waitForExistence(timeout: 15), "missing home.search initially")
        let initialHomeSearchY = search.frame.minY
        XCTAssertGreaterThan(initialHomeSearchY, 40, "unexpected initial home.search Y: \(initialHomeSearchY)")

        // 1. Tap the bottom music capsule -> dismiss via top grabber
        let mini = el("music.miniBarTap")
        XCTAssertTrue(mini.waitForExistence(timeout: 10), "missing music.miniBarTap")
        mini.tap()

        let grabber = el("music.dismissGrabber")
        XCTAssertTrue(grabber.waitForExistence(timeout: 10), "missing music.dismissGrabber")
        usleep(400_000)
        grabber.tap()

        XCTAssertTrue(search.waitForExistence(timeout: 10), "missing home.search after grabber dismiss")
        usleep(400_000)
        let afterGrabberY = search.frame.minY
        XCTAssertGreaterThan(
            afterGrabberY,
            40,
            "Top safe area collapsed after grabber dismiss: initial=\(initialHomeSearchY) after=\(afterGrabberY)"
        )

        // 2. Tap the music capsule again -> dismiss via downward swipe
        XCTAssertTrue(mini.waitForExistence(timeout: 10), "missing music.miniBarTap before 2nd open")
        mini.tap()
        XCTAssertTrue(grabber.waitForExistence(timeout: 10), "missing music.dismissGrabber on 2nd open")
        usleep(400_000)
        app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.35))
            .press(forDuration: 0.05, thenDragTo: app.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.90)))

        XCTAssertTrue(search.waitForExistence(timeout: 10), "missing home.search after swipe dismiss")
        usleep(400_000)
        let afterSwipeY = search.frame.minY
        XCTAssertGreaterThan(
            afterSwipeY,
            40,
            "Top safe area collapsed after swipe dismiss: initial=\(initialHomeSearchY) after=\(afterSwipeY)"
        )

        // 3. Verify sibling root tabs (找剧 / 音乐) also keep their top safe area
        let discoverTab = app.tabBars.buttons["找剧"].firstMatch
        if discoverTab.waitForExistence(timeout: 5) {
            discoverTab.tap()
        } else {
            el("tab.2").tap()
        }
        let rankBtn = app.buttons["榜单"].firstMatch
        XCTAssertTrue(rankBtn.waitForExistence(timeout: 8), "missing 榜单 in 找剧 tab")
        XCTAssertGreaterThan(rankBtn.frame.minY, 40, "找剧 top safe area collapsed: \(rankBtn.frame.minY)")

        let musicTab = app.tabBars.buttons["音乐"].firstMatch
        if musicTab.waitForExistence(timeout: 5) {
            musicTab.tap()
        } else {
            el("tab.3").tap()
        }
        let musicSettingsBtn = app.buttons["音乐与音源设置"].firstMatch
        XCTAssertTrue(musicSettingsBtn.waitForExistence(timeout: 8), "missing gear button in 音乐 tab")
        XCTAssertGreaterThan(musicSettingsBtn.frame.minY, 40, "音乐 top safe area collapsed: \(musicSettingsBtn.frame.minY)")
    }
}
