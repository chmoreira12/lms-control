"""Real Angular mutation forms in Chromium, fresh disposable lab only."""
import sys
import uuid
from playwright.sync_api import sync_playwright, expect
from moodle_browser_engine import login

EDGE = "http://localhost:18083"
UI = EDGE + "/ui/"
STAGE = "startup"


def confirm(page):
    page.get_by_role("checkbox", name="Confirmo a alteração no Moodle.").check()
    page.get_by_role("button", name="Confirmar alteração").click()
    expect(page.get_by_text("Alteração concluída no Moodle.", exact=True)).to_be_visible(timeout=65000)


def main():
    global STAGE
    with sync_playwright() as playwright:
        instance = playwright.chromium.launch(headless=True)
        context = instance.new_context(viewport={"width": 1366, "height": 900})
        try:
            page = context.new_page()
            page.set_default_timeout(30000)
            STAGE = "login"
            login(page, "lab_manager_001")
            page.goto(UI)
            page.get_by_role("link", name="Entrar pelo Moodle").click()
            page.get_by_role("button", name="Confirmar autorização").click()
            page.wait_for_url(UI)
            expect(page.get_by_role("button", name="Nova categoria")).to_be_visible()
            suffix = uuid.uuid4().hex[:10]
            name = "UI Category " + suffix
            STAGE = "create"
            page.get_by_role("button", name="Nova categoria").click()
            page.get_by_label("Categoria pai", exact=True).select_option("0")
            page.get_by_label("Nome da categoria", exact=True).fill(name)
            expect(page.get_by_role("button", name="Confirmar alteração")).to_be_disabled()
            confirm(page)
            row = page.locator(".category-row").filter(has_text=name)
            expect(row).to_have_count(1)
            category = row.get_attribute("data-category-id")
            STAGE = "rename"
            page.get_by_role("button", name="Editar nome", exact=True).click()
            page.get_by_label("Categoria", exact=True).select_option(category)
            renamed = "UI Renamed " + suffix
            page.get_by_label("Nome da categoria", exact=True).fill(renamed)
            confirm(page)
            expect(page.locator(".category-row").filter(has_text=renamed)).to_have_count(1)
            STAGE = "move"
            destination = page.locator(".category-row").filter(has_text="Lab Category 1").get_attribute("data-category-id")
            page.get_by_role("button", name="Mover categoria").click()
            page.get_by_label("Categoria", exact=True).select_option(category)
            page.get_by_label("Categoria pai", exact=True).select_option(destination)
            confirm(page)
            STAGE = "visibility"
            page.get_by_role("button", name="Alterar visibilidade").click()
            page.get_by_label("Categoria", exact=True).select_option(category)
            page.get_by_label("Nova visibilidade").select_option("false")
            confirm(page)
            expect(page.locator(".category-row").filter(has_text=renamed).get_by_text("Oculta", exact=True)).to_be_visible()
            expect(page.get_by_role("heading", name="Histórico das minhas operações")).to_be_visible()
            STAGE = "mobile"
            page.set_viewport_size({"width": 390, "height": 844})
            assert page.evaluate("document.documentElement.scrollWidth <= window.innerWidth")
            STAGE = "logout"
            page.get_by_role("button", name="Sair", exact=True).click()
            expect(page.get_by_text("Sessão encerrada na central.")).to_be_visible()
            expect(page.locator(".operation-history-row")).to_have_count(0)
        finally:
            context.close()
            instance.close()
    print("Category UI writes: real create, rename, move, visibility, confirmation, history and logout verified")


if __name__ == "__main__":
    try:
        main()
    except Exception as error:
        print(f"Category UI write diagnostic: stage={STAGE}; error={type(error).__name__}", file=sys.stderr)
        sys.exit(1)
