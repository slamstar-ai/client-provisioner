package com.lux.provisioner;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * POST /provision, action = check | preview | zip.
 * Nothing is written to the server and nothing is executed.
 */
@WebServlet("/provision")
public class ProvisionServlet extends HttpServlet {
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        req.setCharacterEncoding("UTF-8");
        Map<String, String> p = new LinkedHashMap<>();
        for (Map.Entry<String, String[]> e
                : req.getParameterMap().entrySet()) {

            if (e.getValue().length > 0) {
                p.put(
                    e.getKey(),
                    e.getValue()[0].trim()
                );
            }
        }

        if (p.containsKey("client.baseUrl")) {
            p.put(
                "client.baseUrl",
                PropertiesBuilder.normalizeBaseUrl(
                    p.get("client.baseUrl")
                )
            );
        }

        String action =
            p.getOrDefault(
                "action",
                "preview"
            );
        List<String> problems = Checker.check(p);
        res.setCharacterEncoding("UTF-8");

        if ("check".equals(action)) {
            res.setContentType("text/plain;charset=UTF-8");
            res.getWriter().write(String.join("\n", problems));
            return;
        }
        if (Checker.hasErrors(problems)) {
            res.setStatus(400);
            res.setContentType("text/plain;charset=UTF-8");
            res.getWriter().write(String.join("\n", problems));
            return;
        }
        String props = PropertiesBuilder.properties(p);
        String operationMode = req.getParameter("operationMode");
        boolean updateExisting = "UPDATE_EXISTING".equals(operationMode);
        if ("zip".equals(action)) {
            res.setContentType("application/zip");
            res.setHeader("Content-Disposition", "attachment; filename=\"" + PropertiesBuilder.slug(p) + "-setup-" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd-HHmm")) + ".zip\"");
            new PosixZip()
                .add("client.properties", props.getBytes(StandardCharsets.UTF_8), 0100644)
                .add(updateExisting ? "README-video-mount.txt" : "provision-video-mount.sh", updateExisting ? "UPDATE_EXISTING is build-only; video mount provisioning is intentionally excluded.\n".getBytes(StandardCharsets.UTF_8) : ScriptBuilder.videoMountScript(p).getBytes(StandardCharsets.UTF_8), updateExisting ? 0100644 : 0100755)
                .add(updateExisting ? "update-existing-client-build-only.sh" : "new-client.sh",
                    (updateExisting ? ScriptBuilder.updateExistingBuildOnlyScript() : ScriptBuilder.script(p)).getBytes(StandardCharsets.UTF_8), 0100755)
                .writeTo(res.getOutputStream());
        } else {
            res.setContentType("text/plain;charset=UTF-8");
            res.getWriter().write(props);
        }
    }

    private static void put(ZipOutputStream z, String name, String body) throws IOException {
        z.putNextEntry(new ZipEntry(name));
        z.write(body.getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
    }
}
