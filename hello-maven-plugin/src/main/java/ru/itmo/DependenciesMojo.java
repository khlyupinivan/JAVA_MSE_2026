package ru.itmo;

import java.util.List;
import org.apache.maven.model.Dependency;
import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.Component;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.project.MavenProject;

@Mojo(name = "deps", defaultPhase = LifecyclePhase.PACKAGE)
public class DependenciesMojo extends AbstractMojo {

    @Component
    private MavenProject project;

    @Parameter(property = "hello.deps.scope")
    private String scope;

    /**
     * Выполняет goal deps: выводит количество зависимостей проекта.
     */
    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        List<Dependency> dependencies = project.getDependencies();
        if (dependencies == null) {
            getLog().info("Number of dependencies: 0");
            return;
        }

        long numDependencies = dependencies.stream()
                .filter(d -> {
                    if (scope == null || scope.isEmpty()) {
                        return true;
                    }
                    String depScope = d.getScope();
                    return scope.equals(depScope);
                })
                .count();

        if (scope == null || scope.isEmpty()) {
            getLog().info("Number of dependencies (all scopes): " + numDependencies);
        } else {
            getLog().info("Number of dependencies with scope '" + scope + "': " + numDependencies);
        }
    }
}