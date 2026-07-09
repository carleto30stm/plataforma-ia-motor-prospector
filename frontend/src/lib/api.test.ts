import { api, ApiError } from "./api";

afterEach(() => vi.unstubAllGlobals());

function okJson(body: unknown) {
  return vi.fn().mockResolvedValue(
    new Response(JSON.stringify(body), { status: 200, headers: { "Content-Type": "application/json" } }),
  );
}

test("listWorkspaces GETs /api/workspaces", async () => {
  const fetchMock = okJson([{ id: "w1", owner: "o", name: "n" }]);
  vi.stubGlobal("fetch", fetchMock);

  const result = await api.listWorkspaces();

  expect(fetchMock).toHaveBeenCalledWith("/api/workspaces", expect.objectContaining({ method: "GET" }));
  expect(result[0].id).toBe("w1");
});

test("runProspecting POSTs documents and returns the run", async () => {
  const run = { id: "r1", workspaceId: "w1", createdAt: "2026-07-06T00:00:00Z", result: { idealCustomerProfile: {}, assessments: [] } };
  const fetchMock = okJson(run);
  vi.stubGlobal("fetch", fetchMock);

  const result = await api.runProspecting("w1", [{ type: "MARKDOWN", name: "a.md", content: "hola" }]);

  const [url, init] = fetchMock.mock.calls[0];
  expect(url).toBe("/api/workspaces/w1/prospects");
  expect(init.method).toBe("POST");
  expect(JSON.parse(init.body).documents[0].name).toBe("a.md");
  expect(result.id).toBe("r1");
});

test("non-2xx becomes ApiError with status message", async () => {
  vi.stubGlobal("fetch", vi.fn().mockResolvedValue(new Response("boom", { status: 500 })));

  await expect(api.listWorkspaces()).rejects.toBeInstanceOf(ApiError);
});
