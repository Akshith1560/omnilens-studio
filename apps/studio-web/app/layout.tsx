import "./studio.css";
export const metadata = {
  title: "OmniLens Studio",
  description: "Local photo development and depth editing",
};
export default function Layout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
