import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { EmptyState, ErrorState, LoadingState } from "@/components/ui/status";

describe("status components", () => {
  it("renders loading, empty, and error states accessibly", () => {
    render(<LoadingState label="Loading tests" />);
    expect(screen.getByRole("status")).toHaveTextContent("Loading tests");

    render(<EmptyState title="Nothing here" description="Try another search." />);
    expect(screen.getByText("Nothing here")).toBeInTheDocument();

    render(<ErrorState title="Broken" description="Try again." />);
    expect(screen.getByRole("alert")).toHaveTextContent("Broken");
  });
});
