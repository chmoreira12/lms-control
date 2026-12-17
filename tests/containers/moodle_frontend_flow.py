"""Chromium acceptance of the real Angular UI, not a mocked API.
No screenshot, trace, page body, cookies or URL diagnostics are emitted.
"""
import sys
from playwright.sync_api import sync_playwright, expect
from moodle_browser_engine import login

EDGE = "http://localhost:18083"
UI = EDGE + "/ui/"
STAGE = "startup"


def main():
    global STAGE
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(headless=True)
        context = browser.new_context(viewport={"width": 1366, "height": 900})
        try:
            page = context.new_page()
            page.set_default_timeout(30000)
            STAGE = "anonymous-shell"
            response = page.goto(UI)
            assert response.status == 200
            assert "script-src 'self'" in response.headers["content-security-policy"]
            expect(page.get_by_role("link", name="Entrar pelo Moodle")).to_be_visible()
            expect(page.locator(".category-row")).to_have_count(0)
            STAGE = "moodle-login"
            login(page, "lab_manager_002")
            page.goto(UI)
            page.get_by_role("link", name="Entrar pelo Moodle").click()
            page.get_by_role("button", name="Confirmar autorização").click()
            page.wait_for_url(UI)
            STAGE = "authorized-tree"
            expect(page.locator(".category-row")).to_have_count(3)
            expect(page.get_by_text("Gerente de categoria", exact=True)).to_be_visible()
            expect(page.get_by_text("Lab Category 1", exact=True)).to_be_visible()
            expect(page.get_by_text("Lab Category 2", exact=True)).to_have_count(0)
            STAGE = "tree-interaction"
            page.get_by_role("button", name="Recolher Lab Category 1").click()
            expect(page.locator(".category-row")).to_have_count(1)
            page.get_by_role("searchbox", name="Buscar categorias").fill("1.2")
            expect(page.locator(".category-row")).to_have_count(2)
            expect(page.get_by_text("Lab Subcategory 1.2", exact=True)).to_be_visible()
            page.get_by_role("searchbox", name="Buscar categorias").fill("no-such-category")
            expect(page.get_by_text("Nenhuma categoria encontrada")).to_be_visible()
            page.get_by_role("searchbox", name="Buscar categorias").fill("")
            page.get_by_role("button", name="Expandir", exact=True).click()
            expect(page.locator(".category-row")).to_have_count(3)
            STAGE = "mobile"
            page.set_viewport_size({"width": 390, "height": 844})
            assert page.evaluate("document.documentElement.scrollWidth <= window.innerWidth")
            expect(page.get_by_role("heading", name="Categorias", exact=True)).to_be_visible()
            STAGE = "logout"
            page.get_by_role("button", name="Sair", exact=True).click()
            expect(page.get_by_text("Sessão encerrada na central.")).to_be_visible()
            expect(page.locator(".category-row")).to_have_count(0)
            assert context.request.get(EDGE + "/api/v1/categories").status == 403
            page.reload()
            expect(page.get_by_role("link", name="Entrar pelo Moodle")).to_be_visible()
            expect(page.locator(".category-row")).to_have_count(0)
            STAGE = "static-boundary"
            assert context.request.post(UI).status == 403
            assert context.request.get(EDGE + "/ui/unknown-file.js").status == 404
        finally:
            context.close()
            browser.close()
    print("Frontend: real Angular login, category isolation, tree interaction, mobile and logout verified")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print(f"Frontend diagnostic: stage={STAGE}; error={type(error).__name__}", file=sys.stderr)
        sys.exit(1)
